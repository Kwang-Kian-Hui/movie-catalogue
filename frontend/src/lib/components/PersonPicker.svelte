<script lang="ts">
	import { fetchSearchResults } from '#lib/graphql/search.ts';
	import { HELPER } from '#lib/helper/helper.ts';
	import type { SearchPerson } from '#lib/types/search.ts';

	type Props = {
		id: string;
		selected: SearchPerson | null;
		error?: string;
		onSelect: (person: SearchPerson) => void;
		onClear: () => void;
	};

	let { id, selected, error, onSelect, onClear }: Props = $props();

	const DEBOUNCE_MS = 300;
	const RESULT_LIMIT = 8;

	let query = $state('');
	let people: SearchPerson[] | null = $state(null);
	let loading = $state(false);
	let failed = $state(false);

	let normalized = $derived(HELPER.normalizeSearchQuery(query));
	let searchable = $derived(HELPER.isSearchable(normalized));

	$effect(() => {
		const term = normalized;

		if (!HELPER.isSearchable(term)) {
			people = null;
			loading = false;
			failed = false;
			return;
		}

		loading = true;
		failed = false;
		const controller = new AbortController();

		const timer = setTimeout(async () => {
			try {
				const found = await fetchSearchResults(
					term,
					(input, init) => fetch(input, { ...init, signal: controller.signal }),
					RESULT_LIMIT
				);
				people = found.people;
			} catch {
				if (controller.signal.aborted) return;
				people = null;
				failed = true;
			} finally {
				if (!controller.signal.aborted) loading = false;
			}
		}, DEBOUNCE_MS);

		return () => {
			clearTimeout(timer);
			controller.abort();
		};
	});

	function pick(person: SearchPerson) {
		query = '';
		onSelect(person);
	}
</script>

{#if selected}
	<div
		class="flex items-center justify-between rounded-md border border-slate-300 px-3 py-2 text-sm"
	>
		<span class="font-medium">{selected.name}</span>
		<button type="button" class="text-brand-700 hover:underline" onclick={onClear}>Change</button>
	</div>
{:else}
	<input
		{id}
		type="search"
		autocomplete="off"
		placeholder="Search people by name"
		class="w-full rounded-md border-slate-300"
		bind:value={query}
		aria-invalid={error ? 'true' : undefined}
		aria-describedby={error ? `${id}-error` : undefined}
	/>

	{#if searchable}
		<div class="mt-1 rounded-md border border-slate-200 bg-white text-sm" aria-live="polite">
			{#if failed}
				<p class="p-3 text-red-700">Search failed. Please try again.</p>
			{:else if loading && !people}
				<p class="p-3 text-slate-600">Searching…</p>
			{:else if people && people.length === 0}
				<p class="p-3 text-slate-600">
					No people found for “{normalized}”.
					<a
						href="/people/new"
						target="_blank"
						rel="noopener"
						class="font-medium text-brand-700 hover:underline"
					>
						Create a new person
					</a>
					(opens in a new tab), then search again.
				</p>
			{:else if people}
				<ul>
					{#each people as person (person.id)}
						<li>
							<button
								type="button"
								class="w-full px-3 py-2 text-left hover:bg-slate-50"
								onclick={() => pick(person)}
							>
								{person.name}
							</button>
						</li>
					{/each}
				</ul>
			{/if}
		</div>
	{/if}
{/if}
