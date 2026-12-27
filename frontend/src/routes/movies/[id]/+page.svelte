<script lang="ts">
	import { HELPER } from '#lib/helper/helper.ts';
	import type { PageProps } from './$types';
	import ConfirmDeleteButton from '#lib/components/ConfirmDeleteButton.svelte';
	import { deleteMovie } from '#lib/graphql/movies.ts';

	let { data }: PageProps = $props();

	let movie = $derived(data.movie);
	let credits = $derived(HELPER.getGroupedCredits(movie.credits));
</script>

<svelte:head>
	<title>{movie.title} · Movie Catalogue</title>
</svelte:head>

<a href="/movies" class="text-sm font-medium text-brand-700 hover:underline">← All movies</a>

<article class="mt-4">
	<div class="flex flex-col gap-6 sm:flex-row">
		<div class="w-full max-w-xs shrink-0 self-center sm:self-start">
			{#if movie.artUrl}
				<img
					src={movie.artUrl}
					alt="Poster for {movie.title}"
					class="aspect-2/3 w-full rounded-lg object-cover shadow"
				/>
			{:else}
				<div
					class="flex aspect-2/3 w-full items-center justify-center rounded-lg bg-slate-200 text-sm text-slate-500"
				>
					No artwork
				</div>
			{/if}
		</div>

		<div class="min-w-0 flex-1">
			<div class="flex flex-wrap items-start justify-between gap-3">
				<h1 class="text-3xl font-bold tracking-tight">{movie.title}</h1>
				<div>
					<a href="/movies/{movie.id}/edit" class="btn btn-secondary">Edit</a>
					<ConfirmDeleteButton
						title="Delete this movie?"
						message="“{movie.title}” and its artwork will be permanently deleted. This can't be undone."
						confirmLabel="Delete movie"
						redirectTo="/movies"
                        successMessage="Movie Deleted"
						onDelete={() => deleteMovie(movie.id)}
					/>
				</div>
			</div>

			<p class="mt-1 text-slate-600">
				{HELPER.formatReleaseYear(movie.releaseDate)} · {HELPER.formatDuration(movie.duration)} · {HELPER.formatStatusLabel(
					movie.status
				)}
			</p>

			{#if movie.genres.length > 0}
				<ul class="mt-3 flex flex-wrap gap-2" aria-label="Genres">
					{#each movie.genres as genre (genre.id)}
						<li class="rounded-full bg-slate-100 px-3 py-1 text-sm text-slate-700">
							{genre.name}
						</li>
					{/each}
				</ul>
			{/if}

			<p class="mt-4 max-w-prose whitespace-pre-line text-slate-800">
				{movie.description ?? 'No description yet.'}
			</p>
		</div>
	</div>

	<section aria-labelledby="cast-heading" class="mt-10">
		<h2 id="cast-heading" class="text-xl font-semibold">Cast</h2>
		{#if credits.cast.length === 0}
			<p class="mt-2 text-slate-600">No cast listed yet.</p>
		{:else}
			<ul class="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
				{#each credits.cast as credit (credit.id)}
					<li class="rounded-lg border border-slate-200 p-3">
						<a href="/people/{credit.person.id}" class="font-medium hover:underline">
							{credit.person.name}
						</a>
						{#if credit.characterName}
							<p class="text-sm text-slate-600">as {credit.characterName}</p>
						{/if}
					</li>
				{/each}
			</ul>
		{/if}
	</section>

	<section aria-labelledby="crew-heading" class="mt-10">
		<h2 id="crew-heading" class="text-xl font-semibold">Crew</h2>
		{#if credits.crew.length === 0}
			<p class="mt-2 text-slate-600">No crew listed yet.</p>
		{:else}
			<dl class="mt-3 space-y-2">
				{#each credits.crew as group (group.role)}
					<div class="flex flex-col gap-1 sm:flex-row sm:gap-4">
						<dt class="w-44 shrink-0 font-medium text-slate-700">
							{HELPER.formatRoleLabel(group.role)}
						</dt>
						<dd>
							{#each group.members as credit, index (credit.id)}
								<a href="/people/{credit.person.id}" class="hover:underline">
									{credit.person.name}
								</a>{index < group.members.length - 1 ? ', ' : ''}
							{/each}
						</dd>
					</div>
				{/each}
			</dl>
		{/if}
	</section>
</article>
