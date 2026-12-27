<script lang="ts">
	import { HELPER } from '#lib/helper/helper.ts';
	import type { PageProps } from './$types';
	import ConfirmDeleteButton from '#lib/components/ConfirmDeleteButton.svelte';
	import { deletePerson } from '#lib/graphql/people.ts';

	let { data }: PageProps = $props();

	let person = $derived(data.person);
	let filmography = $derived(HELPER.sortCreditsNewestFirst(person.credits));
</script>

<svelte:head>
	<title>{person.name} · Movie Catalogue</title>
</svelte:head>

<a href="/people" class="text-sm font-medium text-brand-700 hover:underline">← Cast and creators</a>

<article class="mt-4">
	<div class="flex flex-wrap items-start justify-between gap-3">
		<h1 class="text-3xl font-bold tracking-tight">{person.name}</h1>
		<div class="flex gap-2">
			<a href="/people/{person.id}/edit" class="btn btn-secondary">Edit</a>
			<ConfirmDeleteButton
				title="Delete this person?"
				message="“{person.name}” will be permanently deleted. People who are still credited on a movie can't be deleted: remove their credits first."
				confirmLabel="Delete person"
				redirectTo="/people"
				successMessage="Person Deleted"
				onDelete={() => deletePerson(person.id)}
			/>
		</div>
	</div>

	<p class="mt-3 max-w-prose whitespace-pre-line text-slate-800">
		{person.description ?? 'No description yet.'}
	</p>

	<section aria-labelledby="filmography-heading" class="mt-8">
		<h2 id="filmography-heading" class="text-xl font-semibold">Filmography</h2>

		{#if filmography.length === 0}
			<p class="mt-2 text-slate-600">No credits yet.</p>
		{:else}
			<ul class="mt-3 divide-y divide-slate-200 rounded-lg border border-slate-200">
				{#each filmography as credit}
					<li class="flex items-baseline gap-4 px-3 py-2">
						<span class="w-12 shrink-0 text-sm text-slate-500">
							{HELPER.formatReleaseYear(credit.movie.releaseDate)}
						</span>
						<div class="min-w-0">
							<a href="/movies/{credit.movie.id}" class="font-medium hover:underline">
								{credit.movie.title}
							</a>
							<p class="text-sm text-slate-600">
								{HELPER.formatRoleLabel(credit.role)}{credit.characterName
									? ` as ${credit.characterName}`
									: ''}
							</p>
						</div>
					</li>
				{/each}
			</ul>
		{/if}
	</section>
</article>
