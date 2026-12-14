import clsx, { type ClassValue } from 'clsx';

/** Compose conditional class names. */
export const cn = (...classes: ClassValue[]): string => clsx(classes);
