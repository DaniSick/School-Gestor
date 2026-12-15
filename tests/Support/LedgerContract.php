<?php

namespace Tests\Support;

use Illuminate\Http\Client\Request;
use Opis\JsonSchema\Errors\ErrorFormatter;
use Opis\JsonSchema\Helper;
use Opis\JsonSchema\Validator;
use Symfony\Component\Yaml\Yaml;

/**
 * Checks HTTP exchanges against contracts/ledger-core.openapi.yaml, the spec the Java service
 * proves it serves. Both sides tested against one file is what keeps them from drifting apart.
 */
final class LedgerContract
{
    private const ID = 'https://ledgerflow.test/openapi.json';

    private static ?self $instance = null;

    private function __construct(private readonly array $spec, private readonly Validator $validator) {}

    public static function load(): self
    {
        return self::$instance ??= (function () {
            $spec = Yaml::parseFile(base_path('contracts/ledger-core.openapi.yaml'));
            $validator = new Validator;
            $validator->resolver()->registerRaw(Helper::toJSON($spec), self::ID);

            return new self($spec, $validator);
        })();
    }

    /** @return list<string> problems found in the request our client sent */
    public function checkRequest(Request $request): array
    {
        $path = (string) parse_url($request->url(), PHP_URL_PATH);
        [$template, $operation] = $this->operation($request->method(), $path);
        if (! $operation) {
            return ["{$request->method()} {$path} is not in the contract"];
        }

        $problems = [];
        parse_str((string) parse_url($request->url(), PHP_URL_QUERY), $query);
        $declared = array_column(array_filter($operation['parameters'] ?? [], fn ($p) => $p['in'] === 'query'), null, 'name');
        foreach (array_diff_key($query, $declared) as $name => $_) {
            $problems[] = "unknown query parameter {$name}";
        }
        foreach ($declared as $name => $parameter) {
            if (($parameter['required'] ?? false) && ! isset($query[$name])) {
                $problems[] = "missing query parameter {$name}";
            }
        }

        if (isset($operation['requestBody'])) {
            $pointer = $this->pointer('paths', $template, strtolower($request->method()), 'requestBody', 'content', 'application/json', 'schema');
            $body = json_decode($request->body());
            array_push($problems, ...$this->validate($body, $pointer), ...$this->unknownFields($body, $operation['requestBody']['content']['application/json']['schema']));
        }

        return array_map(fn ($p) => "request {$request->method()} {$path}: {$p}", $problems);
    }

    /** @return list<string> problems found in the response a test pretends the service gave */
    public function checkResponse(string $method, string $path, int $status, mixed $body): array
    {
        [$template, $operation] = $this->operation($method, $path);
        $response = $operation['responses'][$status] ?? $operation['responses'][(string) $status] ?? null;
        if (! $response) {
            return ["{$method} {$path} does not document status {$status}"];
        }
        if (! isset($response['content']['application/json'])) {
            return [];
        }

        $pointer = $this->pointer('paths', $template, strtolower($method), 'responses', (string) $status, 'content', 'application/json', 'schema');

        $data = Helper::toJSON($body);
        $problems = [...$this->validate($data, $pointer), ...$this->unknownFields($data, $response['content']['application/json']['schema'])];

        return array_map(fn ($p) => "response {$method} {$path} {$status}: {$p}", $problems);
    }

    /** @return array{0: string, 1: ?array} most specific matching template (literal segments win) */
    private function operation(string $method, string $path): array
    {
        $matches = array_filter(array_keys($this->spec['paths']), fn ($template) => preg_match(
            '#^'.preg_replace('#\\\\\{[^/]+\\\\\}#', '[^/]+', preg_quote($template, '#')).'$#', $path,
        ));
        usort($matches, fn ($a, $b) => substr_count($a, '{') <=> substr_count($b, '{'));
        $template = $matches[0] ?? '';

        return [$template, $this->spec['paths'][$template][strtolower($method)] ?? null];
    }

    private function pointer(string ...$segments): string
    {
        return self::ID.'#/'.implode('/', array_map(
            fn ($s) => rawurlencode(str_replace(['~', '/'], ['~0', '~1'], $s)), $segments,
        ));
    }

    /** @return list<string> */
    private function validate(mixed $data, string $pointer): array
    {
        $result = $this->validator->validate($data, (object) ['$ref' => $pointer]);
        if ($result->isValid()) {
            return [];
        }
        $problems = [];
        foreach ((new ErrorFormatter)->format($result->error()) as $at => $messages) {
            $problems[] = "{$at} ".implode(', ', $messages);
        }

        return $problems;
    }

    /** JSON Schema ignores undeclared properties; here they mean a typo or a stale field. */
    private function unknownFields(mixed $data, array $schema, string $at = ''): array
    {
        if (isset($schema['$ref'])) {
            $schema = $this->spec['components']['schemas'][basename($schema['$ref'])];
        }
        $problems = [];
        if (is_object($data)) {
            if (! isset($schema['properties'])) {
                return []; // free-form map, e.g. validation errors by field
            }
            foreach (get_object_vars($data) as $name => $value) {
                isset($schema['properties'][$name])
                    ? array_push($problems, ...$this->unknownFields($value, $schema['properties'][$name], "{$at}/{$name}"))
                    : $problems[] = "unknown field {$at}/{$name}";
            }
        } elseif (is_array($data) && isset($schema['items'])) {
            foreach ($data as $i => $item) {
                array_push($problems, ...$this->unknownFields($item, $schema['items'], "{$at}/{$i}"));
            }
        }

        return $problems;
    }
}
