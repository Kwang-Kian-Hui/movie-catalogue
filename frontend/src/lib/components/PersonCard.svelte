<script lang="ts">
	import type { PersonSummary } from '#lib/types/person.ts';

	let { person }: { person: PersonSummary } = $props();

	let initials = $derived(
		person.name
			.split(' ')
			.filter(Boolean)
			.slice(0, 2)
			.map((part) => part.charAt(0).toUpperCase())
			.join('')
	);
</script>

<a
	href="/people/{person.id}"
	class="flex items-center gap-3 rounded-lg border border-slate-200 p-3 hover:bg-slate-50"
>
	<span
		class="flex size-10 shrink-0 items-center justify-center rounded-full bg-brand-100 text-sm font-semibold text-brand-700"
		aria-hidden="true"
	>
		{initials}
	</span>
	<span class="truncate font-medium">{person.name}</span>
</a>
