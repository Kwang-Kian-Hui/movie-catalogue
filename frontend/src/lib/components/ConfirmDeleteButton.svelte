<script lang="ts">
	import { goto } from '$app/navigation';
	import ConfirmDialog from '#lib/components/ConfirmDialog.svelte';
	import { GraphQLError } from '#lib/graphql/errors.ts';

	type Props = {
		title: string;
		message: string;
		confirmLabel: string;
		redirectTo: string;
		onDelete: () => Promise<unknown>;
	};

	let { title, message, confirmLabel, redirectTo, onDelete }: Props = $props();

	let open = $state(false);
	let pending = $state(false);
	let error: string | null = $state(null);

	function ask() {
		error = null;
		open = true;
	}

	function cancel() {
		if (!pending) open = false;
	}

	async function confirm() {
		pending = true;
		error = null;
		try {
			await onDelete();
			await goto(redirectTo);
		} catch (e) {
			error =
				e instanceof GraphQLError
					? e.userMessage
					: 'Something went wrong while deleting. Please try again.';
		} finally {
			pending = false;
		}
	}
</script>

<button type="button" class="btn btn-danger" onclick={ask}>Delete</button>

<ConfirmDialog
	{open}
	{title}
	{message}
	{confirmLabel}
	{pending}
	{error}
	onConfirm={confirm}
	onCancel={cancel}
/>
