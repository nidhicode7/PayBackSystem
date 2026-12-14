/// <reference types="vite/client" />
declare module '*.vue' {
	const component: Record<string, unknown>
	export default component
}

declare module '@vue/runtime-dom' {
	interface HTMLAttributes {
		'data-slot'?: string
	}
}

export {}
