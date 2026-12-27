<script lang="ts">
	import { addMovieCredit, deleteMovieCredit, updateMovieCredit } from '#lib/graphql/credits.ts';
	import ConfirmDialog from '#lib/components/ConfirmDialog.svelte';
	import FormField from '#lib/components/FormField.svelte';
	import PersonPicker from '#lib/components/PersonPicker.svelte';
	import {
		CHARACTER_ROLE,
		toCreditDetails,
		validateCreditForm,
		type CreditFormValues
	} from '#lib/credit-form.ts';
	import { GraphQLError } from '#lib/graphql/errors.ts';
	import { HELPER } from '#lib/helper/helper.ts';
	import { PEOPLE_ROLES } from '#lib/people-list.ts';
	import type { MovieCredit } from '#lib/types/movie.ts';
	import type { SearchPerson } from '#lib/types/search.ts';
	import { toasts } from '#lib/toast.svelte.ts';

	type Props = {
		movieId: string;
		credits: MovieCredit[];
		onChanged: () => Promise<void>;
	};

	let { movieId, credits, onChanged }: Props = $props();

	const inputClass = 'w-full rounded-md border-slate-300';
	const genericError = 'Something went wrong. Please try again.';

	function messageFor(error: unknown): string {
		return error instanceof GraphQLError ? error.userMessage : genericError;
	}

	let listed = $derived.by(() => {
		const { cast, crew } = HELPER.getGroupedCredits(credits);
		return [...cast, ...crew.flatMap((group) => group.members)];
	});

	// --- add ---
	let newPerson: SearchPerson | null = $state(null);
	let newRole = $state(CHARACTER_ROLE);
	let newCharacter = $state('');
	let addAttempted = $state(false);
	let adding = $state(false);
	let addError: string | null = $state(null);

	function newValues(): CreditFormValues {
		return { personId: newPerson?.id ?? '', role: newRole, characterName: newCharacter };
	}

	let addErrors = $derived(addAttempted ? validateCreditForm(newValues(), credits) : {});

	async function add(event: SubmitEvent) {
		event.preventDefault();
		if (adding) return;

		addAttempted = true;
		const values = newValues();
		if (Object.keys(validateCreditForm(values, credits)).length > 0) return;

		adding = true;
		addError = null;
		try {
			await addMovieCredit(movieId, values.personId, toCreditDetails(values));
			toasts.success('Credit added');
			newPerson = null;
			newRole = CHARACTER_ROLE;
			newCharacter = '';
			addAttempted = false;
			await onChanged();
		} catch (error) {
			addError = messageFor(error);
		} finally {
			adding = false;
		}
	}

	// --- edit ---
	let editingId: string | null = $state(null);
	let editRole = $state('');
	let editCharacter = $state('');
	let editAttempted = $state(false);
	let saving = $state(false);
	let editError: string | null = $state(null);

	function startEdit(credit: MovieCredit) {
		editingId = credit.id;
		editRole = credit.role;
		editCharacter = credit.characterName ?? '';
		editAttempted = false;
		editError = null;
	}

	function editValues(credit: MovieCredit): CreditFormValues {
		return { personId: credit.person.id, role: editRole, characterName: editCharacter };
	}

	async function saveEdit(event: SubmitEvent, credit: MovieCredit) {
		event.preventDefault();
		if (saving) return;

		editAttempted = true;
		const values = editValues(credit);
		if (Object.keys(validateCreditForm(values, credits, credit.id)).length > 0) return;

		saving = true;
		editError = null;
		try {
			await updateMovieCredit(credit.id, toCreditDetails(values));
			toasts.success('Credit updated');
			editingId = null;
			await onChanged();
		} catch (error) {
			editError = messageFor(error);
		} finally {
			saving = false;
		}
	}

	// --- remove ---
	let removing: MovieCredit | null = $state(null);
	let removePending = $state(false);
	let removeError: string | null = $state(null);

	async function confirmRemove() {
		if (!removing) return;

		removePending = true;
		removeError = null;
		try {
			await deleteMovieCredit(removing.id);
			toasts.success('Credit removed');
			removing = null;
			await onChanged();
		} catch (error) {
			removeError = messageFor(error);
		} finally {
			removePending = false;
		}
	}
</script>

<div class="space-y-8">
	{#if listed.length === 0}
		<p class="text-slate-600">No cast or crew yet.</p>
	{:else}
		<ul class="divide-y divide-slate-200 rounded-lg border border-slate-200">
			{#each listed as credit (credit.id)}
				<li class="px-3 py-3">
					{#if editingId === credit.id}
						{@const errors = editAttempted
							? validateCreditForm(editValues(credit), credits, credit.id)
							: {}}
						<form novalidate onsubmit={(event) => saveEdit(event, credit)} class="space-y-3">
							<p class="font-medium">{credit.person.name}</p>

							<FormField id="edit-role-{credit.id}" label="Role" error={errors.role}>
								<select
									id="edit-role-{credit.id}"
									class={inputClass}
									bind:value={editRole}
									aria-invalid={errors.role ? 'true' : undefined}
									aria-describedby={errors.role ? `edit-role-${credit.id}-error` : undefined}
								>
									{#each PEOPLE_ROLES as role (role)}
										<option value={role}>{HELPER.formatRoleLabel(role)}</option>
									{/each}
								</select>
							</FormField>

							{#if editRole === CHARACTER_ROLE}
								<FormField
									id="edit-character-{credit.id}"
									label="Character name"
									error={errors.characterName}
								>
									<input
										id="edit-character-{credit.id}"
										type="text"
										class={inputClass}
										bind:value={editCharacter}
										aria-invalid={errors.characterName ? 'true' : undefined}
										aria-describedby={errors.characterName
											? `edit-character-${credit.id}-error`
											: undefined}
									/>
								</FormField>
							{/if}

							{#if editError}
								<p role="alert" class="text-sm text-red-700">{editError}</p>
							{/if}

							<div class="flex gap-2">
								<button type="submit" class="btn btn-primary" disabled={saving}>
									{saving ? 'Saving…' : 'Save'}
								</button>
								<button
									type="button"
									class="btn btn-secondary"
									disabled={saving}
									onclick={() => (editingId = null)}
								>
									Cancel
								</button>
							</div>
						</form>
					{:else}
						<div class="flex flex-wrap items-center justify-between gap-2">
							<div class="min-w-0">
								<a href="/people/{credit.person.id}" class="font-medium hover:underline">
									{credit.person.name}
								</a>
								<p class="text-sm text-slate-600">
									{HELPER.formatRoleLabel(credit.role)}{credit.characterName
										? ` as ${credit.characterName}`
										: ''}
								</p>
							</div>
							<div class="flex gap-2">
								<button type="button" class="btn btn-secondary" onclick={() => startEdit(credit)}>
									Edit
								</button>
								<button
									type="button"
									class="btn btn-secondary"
									onclick={() => {
										removeError = null;
										removing = credit;
									}}
								>
									Remove
								</button>
							</div>
						</div>
					{/if}
				</li>
			{/each}
		</ul>
	{/if}

	<form novalidate onsubmit={add} class="space-y-4 rounded-lg border border-slate-200 p-4">
		<h3 class="font-semibold">Add a credit</h3>

		<FormField id="credit-person" label="Person" error={addErrors.personId}>
			<PersonPicker
				id="credit-person"
				selected={newPerson}
				error={addErrors.personId}
				onSelect={(person) => (newPerson = person)}
				onClear={() => (newPerson = null)}
			/>
		</FormField>

		<div class="grid gap-4 sm:grid-cols-2">
			<FormField id="credit-role" label="Role" error={addErrors.role}>
				<select
					id="credit-role"
					class={inputClass}
					bind:value={newRole}
					aria-invalid={addErrors.role ? 'true' : undefined}
					aria-describedby={addErrors.role ? 'credit-role-error' : undefined}
				>
					{#each PEOPLE_ROLES as role (role)}
						<option value={role}>{HELPER.formatRoleLabel(role)}</option>
					{/each}
				</select>
			</FormField>

			{#if newRole === CHARACTER_ROLE}
				<FormField id="credit-character" label="Character name" error={addErrors.characterName}>
					<input
						id="credit-character"
						type="text"
						class={inputClass}
						bind:value={newCharacter}
						aria-invalid={addErrors.characterName ? 'true' : undefined}
						aria-describedby={addErrors.characterName ? 'credit-character-error' : undefined}
					/>
				</FormField>
			{/if}
		</div>

		{#if addError}
			<p role="alert" class="text-sm text-red-700">{addError}</p>
		{/if}

		<button type="submit" class="btn btn-primary" disabled={adding}>
			{adding ? 'Adding…' : 'Add credit'}
		</button>
	</form>
</div>

<ConfirmDialog
	open={removing !== null}
	title="Remove this credit?"
	message="{removing?.person.name ?? 'This person'} will no longer be listed as {removing
		? HELPER.formatRoleLabel(removing.role).toLowerCase()
		: 'a cast or crew member'} on this movie."
	confirmLabel="Remove credit"
	pendingLabel="Removing…"
	pending={removePending}
	error={removeError}
	onConfirm={confirmRemove}
	onCancel={() => {
		if (!removePending) removing = null;
	}}
/>
