<script lang="ts">
	import { HELPER } from '#lib/helper/helper.ts';
	import type { MovieStatus, MovieSummary } from '#lib/types/movie.ts';

	let { movie }: { movie: MovieSummary } = $props();

	const year = $derived(HELPER.formatReleaseYear(movie.releaseDate));
	const duration = $derived(HELPER.formatDuration(movie.duration));

	const badgeClasses: Record<MovieStatus, string> = {
		COMING_SOON: 'bg-amber-100 text-amber-800',
		AIRING: 'bg-emerald-100 text-emerald-800',
		CANCELLED: 'bg-red-100 text-red-800',
		ENDED: 'bg-slate-200 text-slate-700'
	};
</script>

<a
	href="/movies/{movie.id}"
	class="flex flex-col overflow-hidden rounded-lg border border-slate-200 bg-white shadow-sm transition hover:shadow-md focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brand-600"
>
	<div class="aspect-[2/3] bg-slate-100">
		{#if movie.artUrl}
			<img
				src={movie.artUrl}
				alt="Poster for {movie.title}"
				loading="lazy"
				class="h-full w-full object-cover"
			/>
		{:else}
			<div class="flex h-full items-center justify-center text-sm text-slate-400">No artwork</div>
		{/if}
	</div>

	<div class="flex flex-1 flex-col gap-2 p-3">
		<h2 class="line-clamp-2 font-medium">{movie.title}</h2>

		<p class="text-xs text-slate-500">
			{[year, duration].filter(Boolean).join(' · ')}
		</p>

		<div class="mt-auto flex flex-wrap items-center gap-1">
			<span class="rounded-full px-2 py-0.5 text-xs font-medium {badgeClasses[movie.status]}">
				{HELPER.formatStatusLabel(movie.status)}
			</span>
			{#each movie.genres.slice(0, 2) as genre (genre.id)}
				<span class="rounded-full bg-brand-50 px-2 py-0.5 text-xs text-brand-700">
					{genre.name}
				</span>
			{/each}
		</div>
	</div>
</a>
