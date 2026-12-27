<script lang="ts">
	import { goto } from '$app/navigation';
	import { createPerson } from '#lib/graphql/people.ts';
	import PersonForm from '#lib/components/PersonForm.svelte';
	import { EMPTY_PERSON_FORM } from '#lib/person-form.ts';
	import { toasts } from '#lib/toast.svelte.ts';
	import type { PersonInput } from '#lib/types/person.ts';

	async function save(input: PersonInput) {
		const created = await createPerson(input);
		toasts.success('Person added');
		await goto(`/people/${created.id}`);
	}
</script>

<svelte:head>
	<title>Add person · Movie Catalogue</title>
</svelte:head>

<h1 class="mb-6 text-2xl font-bold tracking-tight">Add person</h1>

<PersonForm
	initial={EMPTY_PERSON_FORM}
	submitLabel="Add person"
	cancelHref="/people"
	onSubmit={save}
/>
