import { Link, type InertiaLinkProps } from '@inertiajs/react';
import type { VariantProps } from 'class-variance-authority';
import { Button, type buttonVariants } from './button';

type ButtonLinkProps = Omit<InertiaLinkProps, 'size'> & VariantProps<typeof buttonVariants>;

/** An Inertia link that looks like a button. */
export function ButtonLink({ variant, size, ...link }: ButtonLinkProps) {
    return (
        <Button variant={variant} size={size} asChild>
            <Link {...link} />
        </Button>
    );
}
