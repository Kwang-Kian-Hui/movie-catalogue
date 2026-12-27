<script lang="ts">
	import { untrack } from 'svelte';
	import FormField from '#lib/components/FormField.svelte';
	import { GraphQLError } from '#lib/graphql/errors.ts';
	import {
		PERSON_DESCRIPTION_MAX_LENGTH,
		firstInvalidPersonField,
		toPersonInput,
		validatePersonForm,
		type PersonFormValues
	} from '#lib/person-form.ts';
	import type { PersonInput } from '#lib/types/person.ts';

	type Props = {
		initial: PersonFormValues;
		submitLabel: string;
		cancelHref: string;
		onSubmit: (input: PersonInput) => Promise<void>;
	};

	let { initial, submitLabel, cancelHref, onSubmit }: Props = $props();

	// The form edits its own copy: later changes to the prop must not overwrite what the user typed.
	let values: PersonFormValues = $state(untrack(() => ({ ...initial })));

	let attempted = $state(false);
	let submitting = $state(false);
	let formError: string | null = $state(null);

	let errors = $derived(attempted ? validatePersonForm(values) : {});

	async function handleSubmit(event: SubmitEvent) {
		event.preventDefault();
		if (submitting) return;

		attempted = true;
		const firstInvalid = firstInvalidPersonField(validatePersonForm(values));
		if (firstInvalid) {
			document.getElementById(`field-${firstInvalid}`)?.focus();
			return;
		}

		submitting = true;
		formError = null;
		try {
			await onSubmit(toPersonInput(values));
		} catch (error) {
			formError =
				error instanceof GraphQLError
					? error.userMessage
					: 'Something went wrong. Please try again.';
		} finally {
			submitting = false;
		}
	}

	const inputClass = 'w-full rounded-md border-slate-300';
</script>

<form novalidate onsubmit={handleSubmit} class="max-w-2xl space-y-4">
	{#if formError}
		<div role="alert" class="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-800">
			{formError}
		</div>
	{/if}

	<FormField id="field-name" label="Name" error={errors.name}>
		<input
			id="field-name"
			type="text"
			class={inputClass}
			bind:value={values.name}
			aria-invalid={errors.name ? 'true' : undefined}
			aria-describedby={errors.name ? 'field-name-error' : undefined}
		/>
	</FormField>

	<FormField
		id="field-description"
		label="Description"
		error={errors.description}
		hint="{values.description.length} / {PERSON_DESCRIPTION_MAX_LENGTH}"
	>
		<textarea
			id="field-description"
			rows="6"
			class={inputClass}
			bind:value={values.description}
			aria-invalid={errors.description ? 'true' : undefined}
			aria-describedby={errors.description ? 'field-description-error' : undefined}></textarea>
	</FormField>

	<div class="flex flex-wrap items-center gap-3">
		<button type="submit" class="btn btn-primary" disabled={submitting}>
			{submitting ? 'Saving…' : submitLabel}
		</button>
		<a href={cancelHref} class="btn btn-secondary">Cancel</a>
	</div>
</form>
