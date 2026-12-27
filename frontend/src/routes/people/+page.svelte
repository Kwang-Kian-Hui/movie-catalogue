<script lang="ts">
	import { goto } from '$app/navigation';
	import { navigating } from '$app/state';
	import PersonCard from '#lib/components/PersonCard.svelte';
	import Pagination from '#lib/components/Pagination.svelte';
	import { HELPER } from '#lib/helper/helper.ts';
	import {
		PEOPLE_ROLES,
		toPeopleSearchParams,
		type PeopleListState,
		type PeopleRole
	} from '#lib/people-list.ts';
	import type { PageProps } from './$types';

	let { data }: PageProps = $props();

	let listState = $derived(data.listState);
	let pageInfo = $derived(data.people.pageInfo);

	function hrefFor(next: PeopleListState): string {
		const query = toPeopleSearchParams(next).toString();
		return query ? `/people?${query}` : '/people';
	}

	function update(changes: Partial<PeopleListState>) {
		goto(hrefFor({ ...listState, page: 1, ...changes }), { reset: false });
	}

	function handleRoleChange(event: Event) {
		const value = (event.currentTarget as HTMLSelectElement).value;
		update({ role: value === '' ? null : (value as PeopleRole) });
	}
</script>

<svelte:head>
	<title>Cast and creators · Movie Catalogue</title>
</svelte:head>

<div class="flex flex-wrap items-end justify-between gap-4">
	<div class="flex flex-wrap items-end gap-4">
		<h1 class="text-2xl font-bold tracking-tight">Cast and creators</h1>
		<a href="/people/new" class="btn btn-primary">Add person</a>
	</div>
	<div>
		<label for="role-filter" class="block text-sm font-medium text-slate-700">Role</label>
		<select
			id="role-filter"
			class="mt-1 rounded-md border-slate-300 text-sm"
			value={listState.role ?? ''}
			onchange={handleRoleChange}
		>
			<option value="">All roles</option>
			{#each PEOPLE_ROLES as role (role)}
				<option value={role}>{HELPER.formatRoleLabel(role)}</option>
			{/each}
		</select>
	</div>
</div>

{#if data.people.items.length === 0}
	<div class="mt-6 rounded-lg border border-dashed border-slate-300 p-8 text-center text-slate-600">
		{#if listState.page > 1}
			<p>There is no page {listState.page}.</p>
			<a
				href={hrefFor({ ...listState, page: 1 })}
				class="mt-2 inline-block text-brand-700 hover:underline"
			>
				Go to the first page
			</a>
		{:else}
			<p>No people found{listState.role ? ' for this role' : ''}.</p>
		{/if}
	</div>
{:else}
	<ul
		class="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-3 {navigating.to ? 'opacity-60' : ''}"
		aria-busy={navigating.to ? 'true' : 'false'}
	>
		{#each data.people.items as person (person.id)}
			<li><PersonCard {person} /></li>
		{/each}
	</ul>

	<Pagination
		page={listState.page}
		totalPages={pageInfo.totalPages}
		hrefFor={(page) => hrefFor({ ...listState, page })}
	/>
{/if}
