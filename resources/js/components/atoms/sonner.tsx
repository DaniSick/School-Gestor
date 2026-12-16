import {
  CircleCheckIcon,
  InfoIcon,
  Loader2Icon,
  OctagonXIcon,
  TriangleAlertIcon,
} from "lucide-react"
import { Toaster as Sonner, type ToasterProps } from "sonner"

/** Tints a toast with a role color over the popover surface, so it follows the active theme. */
const tone = (name: string, role: string) => ({
  [`--${name}-bg`]: `color-mix(in oklab, var(${role}) 12%, var(--popover))`,
  [`--${name}-border`]: `color-mix(in oklab, var(${role}) 35%, var(--popover))`,
  [`--${name}-text`]: `var(${role})`,
})

const Toaster = ({ ...props }: ToasterProps) => {
  return (
    <Sonner
      className="toaster group"
      icons={{
        success: <CircleCheckIcon className="size-4" />,
        info: <InfoIcon className="size-4" />,
        warning: <TriangleAlertIcon className="size-4" />,
        error: <OctagonXIcon className="size-4" />,
        loading: <Loader2Icon className="size-4 animate-spin" />,
      }}
      style={
        {
          "--normal-bg": "var(--popover)",
          "--normal-text": "var(--popover-foreground)",
          "--normal-border": "var(--border)",
          "--border-radius": "var(--radius)",
          ...tone("success", "--success"),
          ...tone("error", "--destructive"),
          ...tone("warning", "--warning"),
          ...tone("info", "--primary"),
        } as React.CSSProperties
      }
      {...props}
    />
  )
}

export { Toaster }
