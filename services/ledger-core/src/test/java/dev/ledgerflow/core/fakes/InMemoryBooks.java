package dev.ledgerflow.core.fakes;

import dev.ledgerflow.core.balance.application.BalanceService;
import dev.ledgerflow.core.balance.application.port.out.BalanceRepository;
import dev.ledgerflow.core.cuenta.application.CuentaService;
import dev.ledgerflow.core.cuenta.application.DefaultChart;
import dev.ledgerflow.core.cuenta.application.port.out.CuentaRepository;
import dev.ledgerflow.core.cuenta.domain.Cuenta;
import dev.ledgerflow.core.cuenta.domain.CuentaData;
import dev.ledgerflow.core.cuenta.domain.CuentaOption;
import dev.ledgerflow.core.cuenta.domain.TipoCuenta;
import dev.ledgerflow.core.empresa.application.EmpresaService;
import dev.ledgerflow.core.empresa.application.port.out.EmpresaRepository;
import dev.ledgerflow.core.empresa.domain.Empresa;
import dev.ledgerflow.core.empresa.domain.EmpresaData;
import dev.ledgerflow.core.empresa.domain.EmpresaOption;
import dev.ledgerflow.core.empresa.domain.Rfc;
import dev.ledgerflow.core.poliza.application.PolizaService;
import dev.ledgerflow.core.poliza.application.port.out.PolizaRepository;
import dev.ledgerflow.core.poliza.domain.Poliza;
import dev.ledgerflow.core.poliza.domain.PolizaData;
import dev.ledgerflow.core.poliza.domain.PolizaHeader;
import dev.ledgerflow.core.shared.application.port.out.AuditTrail;
import dev.ledgerflow.core.shared.domain.EmpresaScope;
import dev.ledgerflow.core.shared.domain.AccountHierarchy;
import dev.ledgerflow.core.shared.domain.Movement;
import dev.ledgerflow.core.shared.domain.Page;
import dev.ledgerflow.core.shared.domain.PageRequest;
import dev.ledgerflow.core.shared.domain.Submission;
import dev.ledgerflow.core.tipopoliza.application.DefaultTiposPoliza;
import dev.ledgerflow.core.tipopoliza.application.TipoPolizaService;
import dev.ledgerflow.core.tipopoliza.application.port.out.TipoPolizaRepository;
import dev.ledgerflow.core.tipopoliza.domain.TipoPoliza;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * The use cases wired by hand to in-memory outbound ports, which share their state like the tables of one database do.
 * There are no transactions here: rollback and locking are covered by the integration tests.
 */
public final class InMemoryBooks {

    private record Owned<T>(long empresaId, T value) {
    }

    private final TreeMap<Long, EmpresaData> empresaRows = new TreeMap<>();
    private final TreeMap<Long, Owned<Cuenta>> cuentaRows = new TreeMap<>();
    private final TreeMap<Long, Owned<TipoPoliza>> tipoRows = new TreeMap<>();
    private final TreeMap<Long, Owned<PolizaData>> polizaRows = new TreeMap<>();
    private long sequence;

    /** Actions recorded in the audit trail, in order. */
    public final List<String> audited = new ArrayList<>();

    private final AuditTrail audit = (action, empresaId, entityId) -> audited.add(action);
    private final Cuentas cuentaRepository = new Cuentas();
    private final Tipos tipoRepository = new Tipos();

    public final EmpresaService empresas = new EmpresaService(new Empresas(),
            List.of(new DefaultTiposPoliza(tipoRepository), new DefaultChart(cuentaRepository)), audit);
    public final BalanceService balances = new BalanceService(new Balances(), empresas, audit);
    public final CuentaService cuentas = new CuentaService(cuentaRepository, balances, empresas, audit);
    public final TipoPolizaService tipos = new TipoPolizaService(tipoRepository, empresas, audit);
    public final PolizaService polizas = new PolizaService(new Polizas(), tipos, cuentas, balances, empresas, audit);

    // ---- fixtures

    public static EmpresaData empresaData(String nombre, String rfc) {
        return new EmpresaData(nombre, nombre + " SA", new Rfc(rfc), "C 1", "555", "a@example.com", "Juan",
                LocalDate.of(2020, 1, 1), null);
    }

    /** New empresa with the default chart and journal types. */
    public long empresa(String nombre) {
        return empresas.create(Submission.of(empresaData(nombre, "EMP%06dAB1".formatted(sequence)))).id();
    }

    public Cuenta cuenta(long empresaId, String numero) {
        return cuentaRepository.list(empresaId).stream()
                .filter(c -> c.data().numero().equals(numero)).findFirst().orElseThrow();
    }

    public long tipo(long empresaId, String tipo) {
        return tipoRepository.list(empresaId).stream().filter(t -> t.tipo().equals(tipo)).findFirst().orElseThrow().id();
    }

    public PolizaData asiento(long empresaId, String debe, String haber, long centavos) {
        return new PolizaData(tipo(empresaId, "Dr"), "x", LocalDate.of(2026, 1, 1), List.of(
                new PolizaData.Linea(cuenta(empresaId, debe).id(), null, centavos, 0L),
                new PolizaData.Linea(cuenta(empresaId, haber).id(), null, 0L, centavos)));
    }

    public long post(long empresaId, String debe, String haber, long centavos) {
        return polizas.create(empresaId, Submission.of(asiento(empresaId, debe, haber, centavos))).header().id();
    }

    /** Balance in cents as "cargo/haber". */
    public String saldo(long empresaId, String numero) {
        Cuenta cuenta = cuenta(empresaId, numero);
        return cuenta.cargo() + "/" + cuenta.haber();
    }

    /** Overwrites a stored balance, simulating drift. */
    public void corruptBalance(long empresaId, String numero, long cargo) {
        Cuenta c = cuenta(empresaId, numero);
        cuentaRows.put(c.id(), new Owned<>(empresaId, new Cuenta(c.id(), c.data(), cargo, c.haber())));
    }

    public int polizaCount() {
        return polizaRows.size();
    }

    // ---- outbound ports

    private static <T> List<T> page(List<T> all, PageRequest page) {
        return all.stream().skip(page.offset()).limit(page.size()).toList();
    }

    private static <T> Optional<T> owned(Map<Long, Owned<T>> rows, long empresaId, long id) {
        return Optional.ofNullable(rows.get(id)).filter(row -> row.empresaId() == empresaId).map(Owned::value);
    }

    private final class Empresas implements EmpresaRepository {

        private List<Empresa> sorted() {
            return empresaRows.entrySet().stream().map(e -> new Empresa(e.getKey(), e.getValue()))
                    .sorted(Comparator.comparing(e -> e.data().nombre())).toList();
        }

        @Override
        public Page<Empresa> page(EmpresaScope scope, PageRequest page) {
            List<Empresa> visible = sorted().stream().filter(e -> scope.includes(e.id())).toList();
            return new Page<>(InMemoryBooks.page(visible, page), visible.size());
        }

        @Override
        public List<EmpresaOption> options(EmpresaScope scope) {
            return sorted().stream().filter(e -> scope.includes(e.id())).map(e -> new EmpresaOption(e.id(), e.data().nombre())).toList();
        }

        @Override
        public Optional<Empresa> find(long id) {
            return Optional.ofNullable(empresaRows.get(id)).map(data -> new Empresa(id, data));
        }

        @Override
        public boolean exists(long id) {
            return empresaRows.containsKey(id);
        }

        @Override
        public boolean lock(long id) {
            return exists(id);
        }

        @Override
        public boolean nombreTaken(String nombre, Long exceptId) {
            return sorted().stream().anyMatch(e -> e.data().nombre().equals(nombre) && !Objects.equals(e.id(), exceptId));
        }

        @Override
        public boolean rfcTaken(Rfc rfc, Long exceptId) {
            return sorted().stream().anyMatch(e -> e.data().rfc().equals(rfc) && !Objects.equals(e.id(), exceptId));
        }

        @Override
        public long insert(EmpresaData data) {
            empresaRows.put(++sequence, data);
            return sequence;
        }

        @Override
        public void update(long id, EmpresaData data) {
            empresaRows.put(id, data);
        }

        @Override
        public void delete(long id) {
            empresaRows.remove(id);
            cuentaRows.values().removeIf(row -> row.empresaId() == id);
            tipoRows.values().removeIf(row -> row.empresaId() == id);
            polizaRows.values().removeIf(row -> row.empresaId() == id);
        }
    }

    private final class Cuentas implements CuentaRepository {

        @Override
        public List<Cuenta> list(long empresaId) {
            return cuentaRows.values().stream().filter(row -> row.empresaId() == empresaId).map(Owned::value)
                    .sorted(Comparator.comparing(c -> c.data().numero())).toList();
        }

        @Override
        public List<CuentaOption> options(long empresaId, TipoCuenta tipo, Long excludeId) {
            return list(empresaId).stream()
                    .filter(c -> (tipo == null || c.data().tipo() == tipo) && !Objects.equals(c.id(), excludeId))
                    .map(c -> new CuentaOption(c.id(), c.data().numero(), c.data().nombre())).toList();
        }

        @Override
        public Optional<Cuenta> find(long empresaId, long id) {
            return owned(cuentaRows, empresaId, id);
        }

        @Override
        public boolean numeroTaken(long empresaId, String numero, Long exceptId) {
            return list(empresaId).stream().anyMatch(c -> c.data().numero().equals(numero) && !Objects.equals(c.id(), exceptId));
        }

        @Override
        public boolean anyWithMovements(Collection<Long> ids) {
            return polizaRows.values().stream().flatMap(row -> row.value().lineas().stream())
                    .anyMatch(linea -> ids.contains(linea.cuentaId()));
        }

        @Override
        public Set<Long> detailAccounts(long empresaId, Collection<Long> ids) {
            return ids.stream().filter(id -> find(empresaId, id).filter(c -> c.data().tipo() == TipoCuenta.DETALLE).isPresent())
                    .collect(Collectors.toSet());
        }

        @Override
        public long insert(long empresaId, CuentaData data) {
            cuentaRows.put(++sequence, new Owned<>(empresaId, new Cuenta(sequence, data, 0, 0)));
            return sequence;
        }

        @Override
        public void update(long empresaId, long id, CuentaData data) {
            Cuenta current = find(empresaId, id).orElseThrow();
            cuentaRows.put(id, new Owned<>(empresaId, new Cuenta(id, data, current.cargo(), current.haber())));
        }

        @Override
        public void delete(long empresaId, long id) {
            cuentaRows.remove(id);
            list(empresaId).stream().filter(c -> Objects.equals(c.data().parentId(), id)).toList()
                    .forEach(child -> delete(empresaId, child.id()));
        }
    }

    private final class Tipos implements TipoPolizaRepository {

        @Override
        public List<TipoPoliza> list(long empresaId) {
            return tipoRows.values().stream().filter(row -> row.empresaId() == empresaId).map(Owned::value)
                    .sorted(Comparator.comparing(TipoPoliza::tipo)).toList();
        }

        @Override
        public Optional<TipoPoliza> find(long empresaId, long id) {
            return owned(tipoRows, empresaId, id);
        }

        @Override
        public boolean tipoTaken(long empresaId, String tipo, Long exceptId) {
            return list(empresaId).stream().anyMatch(t -> t.tipo().equals(tipo) && !Objects.equals(t.id(), exceptId));
        }

        @Override
        public boolean inUse(long id) {
            return polizaRows.values().stream().anyMatch(row -> row.value().tipoPolizaId() == id);
        }

        @Override
        public long insert(long empresaId, String tipo, String descripcion) {
            tipoRows.put(++sequence, new Owned<>(empresaId, new TipoPoliza(sequence, tipo, descripcion)));
            return sequence;
        }

        @Override
        public void update(long empresaId, TipoPoliza tipoPoliza) {
            tipoRows.put(tipoPoliza.id(), new Owned<>(empresaId, tipoPoliza));
        }

        @Override
        public void delete(long empresaId, long id) {
            tipoRows.remove(id);
        }
    }

    private final class Balances implements BalanceRepository {

        @Override
        public AccountHierarchy hierarchy(long empresaId) {
            Map<Long, Long> parents = new HashMap<>();
            cuentaRepository.list(empresaId).forEach(c -> parents.put(c.id(), c.data().parentId()));
            return new AccountHierarchy(parents);
        }

        @Override
        public List<Movement> totals(long empresaId) {
            return polizaRows.values().stream().filter(row -> row.empresaId() == empresaId)
                    .flatMap(row -> row.value().movements().stream()).toList();
        }

        @Override
        public void increment(List<Movement> changes) {
            changes.forEach(m -> set(m, true));
        }

        @Override
        public void replace(List<Movement> balances) {
            balances.forEach(m -> set(m, false));
        }

        private void set(Movement m, boolean add) {
            cuentaRows.computeIfPresent(m.cuentaId(), (id, row) -> {
                Cuenta c = row.value();
                return new Owned<>(row.empresaId(), new Cuenta(id, c.data(),
                        m.cargo() + (add ? c.cargo() : 0), m.haber() + (add ? c.haber() : 0)));
            });
        }
    }

    private final class Polizas implements PolizaRepository {

        @Override
        public Page<PolizaHeader> page(long empresaId, PageRequest page) {
            List<PolizaHeader> all = polizaRows.entrySet().stream().filter(e -> e.getValue().empresaId() == empresaId)
                    .map(e -> header(empresaId, e.getKey(), e.getValue().value()))
                    .sorted(Comparator.comparing(PolizaHeader::fecha).thenComparing(PolizaHeader::id).reversed()).toList();
            return new Page<>(InMemoryBooks.page(all, page), all.size());
        }

        @Override
        public Optional<Poliza> find(long empresaId, long id) {
            return owned(polizaRows, empresaId, id).map(data -> new Poliza(header(empresaId, id, data), data.lineas().stream()
                    .map(l -> {
                        CuentaData c = cuentaRows.get(l.cuentaId()).value().data();
                        return new Poliza.Linea(0, l.descripcion(), l.cargo(), l.abono(),
                                new Poliza.Cuenta(l.cuentaId(), c.numero(), c.nombre()));
                    })
                    .toList()));
        }

        private PolizaHeader header(long empresaId, long id, PolizaData data) {
            TipoPoliza tipo = tipoRepository.find(empresaId, data.tipoPolizaId()).orElseThrow();
            return new PolizaHeader(id, data.fecha(), data.descripcion(), data.totalCargos(), data.totalAbonos(), true,
                    new PolizaHeader.Tipo(tipo.id(), tipo.tipo(), tipo.descripcion()));
        }

        @Override
        public boolean lock(long empresaId, long id) {
            return owned(polizaRows, empresaId, id).isPresent();
        }

        @Override
        public List<Movement> movements(long polizaId) {
            return polizaRows.get(polizaId).value().movements();
        }

        @Override
        public long insert(long empresaId, PolizaData data) {
            polizaRows.put(++sequence, new Owned<>(empresaId, data));
            return sequence;
        }

        @Override
        public void replace(long empresaId, long id, PolizaData data) {
            polizaRows.put(id, new Owned<>(empresaId, data));
        }
    }
}
