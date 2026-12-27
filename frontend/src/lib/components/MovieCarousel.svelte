<script lang="ts">
	import MovieCard from '#lib/components/MovieCard.svelte';
	import { HELPER } from '#lib/helper/helper.ts';
	import type { MovieSummary } from '#lib/types/movie.ts';

	let { movies, label }: { movies: MovieSummary[]; label: string } = $props();

	let scroller: HTMLDivElement | undefined = $state();
	let atStart = $state(true);
	let atEnd = $state(true);

	function updateEdges() {
		if (!scroller) return;

		const edges = HELPER.getScrollEdges(
			scroller.scrollLeft,
			scroller.clientWidth,
			scroller.scrollWidth
		);
		atStart = edges.atStart;
		atEnd = edges.atEnd;
	}

	function scrollByPage(direction: 1 | -1) {
		if (!scroller) return;

		const reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
		scroller.scrollBy({
			left: direction * scroller.clientWidth * 0.8,
			behavior: reduceMotion ? 'auto' : 'smooth'
		});
	}

	$effect(() => {
		if (!scroller) return;

		void movies.length;
		updateEdges();

		const observer = new ResizeObserver(updateEdges);
		observer.observe(scroller);
		return () => observer.disconnect();
	});
</script>

<div class="relative">
	<!-- svelte-ignore a11y_no_noninteractive_tabindex -->
	<div
		bind:this={scroller}
		onscroll={updateEdges}
		role="region"
		aria-label={label}
		tabindex="0"
		class="snap-x snap-mandatory overflow-x-auto pb-3 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-600"
	>
		<ul class="flex gap-4">
			{#each movies as movie (movie.id)}
				<li class="w-40 shrink-0 snap-start sm:w-48">
					<MovieCard {movie} />
				</li>
			{/each}
		</ul>
	</div>

	{#if !(atStart && atEnd)}
		<button
			type="button"
			class="btn btn-secondary absolute top-1/3 -left-4 hidden shadow sm:inline-flex"
			aria-label="Previous movies"
			disabled={atStart}
			onclick={() => scrollByPage(-1)}
		>
			<span aria-hidden="true">‹</span>
		</button>
		<button
			type="button"
			class="btn btn-secondary absolute top-1/3 -right-4 hidden shadow sm:inline-flex"
			aria-label="Next movies"
			disabled={atEnd}
			onclick={() => scrollByPage(1)}
		>
			<span aria-hidden="true">›</span>
		</button>
	{/if}
</div>
