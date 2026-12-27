<script lang="ts">
	import { afterNavigate, goto } from '$app/navigation';
	import { fetchSearchResults } from '#lib/graphql/search.ts';
	import { HELPER } from '#lib/helper/helper.ts';
	import type { SearchResult } from '#lib/types/search.ts';

	const DEBOUNCE_MS = 300;

	let query = $state('');
	let open = $state(false);
	let loading = $state(false);
	let failed = $state(false);
	let result: SearchResult | null = $state(null);
	let activeIndex = $state(-1);

	let normalized = $derived(HELPER.normalizeSearchQuery(query));
	let searchable = $derived(HELPER.isSearchable(normalized));
	let options = $derived(result && searchable ? HELPER.buildSearchOptions(result, normalized) : []);
	let hasMatches = $derived(options.length > 1);

	let status = $derived.by(() => {
		if (!searchable) return '';
		if (loading) return 'Searching';
		if (failed) return 'Search failed';
		return hasMatches ? `${options.length - 1} results` : 'No results';
	});

	$effect(() => {
		const term = normalized;

		if (!HELPER.isSearchable(term)) {
			result = null;
			loading = false;
			failed = false;
			return;
		}

		loading = true;
		failed = false;
		const controller = new AbortController();

		const timer = setTimeout(async () => {
			try {
				const found = await fetchSearchResults(term, (input, init) =>
					fetch(input, { ...init, signal: controller.signal })
				);
				result = found;
				activeIndex = -1;
			} catch {
				if (controller.signal.aborted) return;
				result = null;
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

	afterNavigate(() => {
		open = false;
		activeIndex = -1;
	});

	function close() {
		open = false;
		activeIndex = -1;
	}

	function handleFocusOut(event: FocusEvent) {
		const next = event.relatedTarget;
		if (next instanceof Node && event.currentTarget instanceof Node) {
			if (event.currentTarget.contains(next)) return;
		}
		close();
	}

	function handleKeydown(event: KeyboardEvent) {
		switch (event.key) {
			case 'ArrowDown':
			case 'ArrowUp':
				event.preventDefault();
				open = true;
				activeIndex = HELPER.moveActiveIndex(
					activeIndex,
					event.key === 'ArrowDown' ? 1 : -1,
					options.length
				);
				break;
			case 'Escape':
				close();
				break;
			case 'Enter': {
				if (!searchable) return;
				event.preventDefault();
				const target = options[activeIndex]?.href ?? HELPER.buildSearchHref(normalized);
				close();
				goto(target);
				break;
			}
		}
	}
</script>

<div class="relative w-full" onfocusout={handleFocusOut}>
	<label for="global-search" class="sr-only">Search movies and people</label>
	<input
		id="global-search"
		type="search"
		role="combobox"
		autocomplete="off"
		placeholder="Search movies and people"
		class="w-full rounded-md border-slate-300 pr-9 text-sm"
		aria-expanded={open && searchable}
		aria-controls="search-listbox"
		aria-autocomplete="list"
		aria-activedescendant={activeIndex >= 0
			? `search-option-${options[activeIndex]?.id}`
			: undefined}
		bind:value={query}
		oninput={() => (open = true)}
		onfocus={() => (open = true)}
		onkeydown={handleKeydown}
	/>

	{#if loading}
		<span
			class="absolute top-1/2 right-3 size-4 -translate-y-1/2 animate-spin rounded-full border-2 border-slate-300 border-t-brand-600"
			aria-hidden="true"
		></span>
	{/if}

	<div class="sr-only" role="status" aria-live="polite">{status}</div>

	{#if open && searchable}
		<div
			class="absolute z-20 mt-1 max-h-96 w-full overflow-y-auto rounded-md border border-slate-200 bg-white shadow-lg sm:min-w-80"
		>
			{#if failed}
				<p class="p-3 text-sm text-red-700">Search failed. Please try again.</p>
			{:else if loading && !result}
				<p class="p-3 text-sm text-slate-600">Searching…</p>
			{:else if result}
				{#if !hasMatches}
					<p class="p-3 text-sm text-slate-600">No results for “{normalized}”.</p>
				{/if}

				<ul id="search-listbox" role="listbox" aria-label="Search results">
					{#each options as option, index (option.id)}
						{#if hasMatches || option.group === 'all'}
							{#if option.group !== 'all' && options[index - 1]?.group !== option.group}
								<li
									role="presentation"
									class="px-3 pt-2 pb-1 text-xs font-semibold tracking-wide text-slate-500 uppercase"
								>
									{option.group === 'movies' ? 'Movies' : 'People'}
								</li>
							{/if}
							<li
								id="search-option-{option.id}"
								role="option"
								aria-selected={index === activeIndex}
								class="{index === activeIndex ? 'bg-slate-100' : ''} hover:bg-slate-50"
							>
								<a
									href={option.href}
									tabindex="-1"
									class="flex items-baseline justify-between gap-3 px-3 py-2 text-sm {option.group ===
									'all'
										? 'font-medium text-brand-700'
										: ''}"
								>
									<span class="truncate">{option.label}</span>
									{#if option.detail}
										<span class="shrink-0 text-slate-500">{option.detail}</span>
									{/if}
								</a>
							</li>
						{/if}
					{/each}
				</ul>
			{/if}
		</div>
	{/if}
</div>
