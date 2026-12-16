import { cn } from 'cn';

interface BalanceScaleProps {
    /** Whether each pan carries its weight; the beam leans to the loaded side. */
    left: boolean;
    right: boolean;
    className?: string;
}

const MOVE = 'transition-transform duration-700 ease-[cubic-bezier(0.34,1.56,0.64,1)] motion-reduce:transition-none';

function Pan({ x, tilt, loaded }: { x: number; tilt: number; loaded: boolean }) {
    return (
        <g transform={`translate(${x} 48)`}>
            {/* Counter-rotates so the pan always hangs straight down. */}
            <g className={MOVE} style={{ transform: `rotate(${-tilt}deg)` }}>
                <path d="M0 0 L-44 88 M0 0 L44 88" className="fill-none stroke-current opacity-40" strokeWidth="2" />
                <g
                    className={cn('transition duration-500 ease-in motion-reduce:transition-none', !loaded && 'opacity-0')}
                    style={{ transform: loaded ? 'none' : 'translateY(-44px)' }}
                >
                    {[0, 1, 2].map((i) => (
                        <g key={i} transform={`translate(${[0, -3, 2][i]} ${-i * 12})`}>
                            <rect x="-22" y="75" width="44" height="13" rx="4" className="fill-primary" />
                            <rect x="-22" y="75" width="44" height="4" rx="2" className="fill-primary-foreground opacity-30" />
                        </g>
                    ))}
                </g>
                <path d="M-52 88 H52 C48 110 24 118 0 118 C-24 118 -48 110 -52 88 Z" className="fill-card" />
                <path d="M0 118 C24 118 48 110 52 88 H22 C22 104 14 114 0 118 Z" className="fill-primary opacity-15" />
                <circle r="5" className="fill-current" />
            </g>
        </g>
    );
}

/** Two-pan balance: the picture of double-entry bookkeeping. Decorative. */
export function BalanceScale({ left, right, className }: BalanceScaleProps) {
    const tilt = left === right ? 0 : left ? -9 : 9;

    return (
        <svg viewBox="0 0 400 250" aria-hidden className={className}>
            <ellipse cx="200" cy="238" rx="92" ry="8" className="fill-current opacity-10" />
            <path d="M194 48 H206 L211 222 H189 Z" className="fill-current" />
            <path d="M138 236 C138 224 160 218 200 218 C240 218 262 224 262 236 Z" className="fill-current" />
            <g className={MOVE} style={{ transform: `rotate(${tilt}deg)`, transformOrigin: '200px 48px' }}>
                <path d="M70 45 Q200 34 330 45 V51 Q200 60 70 51 Z" className="fill-current" />
                <Pan x={70} tilt={tilt} loaded={left} />
                <Pan x={330} tilt={tilt} loaded={right} />
            </g>
            <circle cx="200" cy="48" r="13" className="fill-primary" />
            <circle cx="200" cy="48" r="5" className="fill-primary-foreground" />
        </svg>
    );
}
