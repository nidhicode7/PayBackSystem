import { toast as sonnerToast } from 'vue-sonner'
import type { ExternalToast } from 'vue-sonner'

export type ToasterToast = ExternalToast & {
  id: string | number
  title?: string
  description?: string
  action?: ExternalToast['action']
  variant?: 'default' | 'destructive' | 'success' | 'warning' | 'info'
  open?: boolean
  onOpenChange?: (open: boolean) => void
}

type ToastInput = Omit<ToasterToast, 'id'>

function getMessage(title?: string, description?: string) {
  return title ?? description ?? ''
}

function getOptions(props: ToastInput) {
  const { title, description, ...rest } = props
  return {
    ...rest,
    description: title ? description : undefined,
  }
}

function showToast(props: ToastInput) {
  const { variant } = props
  const message = getMessage(props.title, props.description)
  const options = getOptions(props)

  switch (variant) {
    case 'destructive':
      return sonnerToast.error(message, options)
    case 'success':
      return sonnerToast.success(message, options)
    case 'warning':
      return sonnerToast.warning(message, options)
    case 'info':
      return sonnerToast.info(message, options)
    default:
      return sonnerToast(message, options)
  }
}

export function toast(props: ToastInput) {
  const id = showToast(props)

  return {
    id: String(id),
    dismiss: () => sonnerToast.dismiss(id),
    update: (next: Partial<ToasterToast>) => {
      const merged = { ...props, ...next } as ToastInput
      const message = getMessage(merged.title, merged.description)
      const options = { ...getOptions(merged), id } as ExternalToast
      sonnerToast(message, options)
    },
  }
}

export function useToast() {
  return {
    toast,
    dismiss: (toastId?: string | number) => sonnerToast.dismiss(toastId),
  }
}
