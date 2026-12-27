<script lang="ts">
	import { goto } from '$app/navigation';
	import { updatePerson } from '#lib/graphql/people.ts';
	import PersonForm from '#lib/components/PersonForm.svelte';
	import { toPersonFormValues } from '#lib/person-form.ts';
	import { toasts } from '#lib/toast.svelte.ts';
	import type { PersonInput } from '#lib/types/person.ts';
	import type { PageProps } from './$types';

	let { data }: PageProps = $props();

	async function save(input: PersonInput) {
		await updatePerson(data.person.id, input);
		toasts.success('Person updated');
		await goto(`/people/${data.person.id}`);
	}
</script>

<svelte:head>
	<title>Edit {data.person.name} · Movie Catalogue</title>
</svelte:head>

<h1 class="mb-6 text-2xl font-bold tracking-tight">Edit person</h1>

<PersonForm
	initial={toPersonFormValues(data.person)}
	submitLabel="Save changes"
	cancelHref="/people/{data.person.id}"
	onSubmit={save}
/>
