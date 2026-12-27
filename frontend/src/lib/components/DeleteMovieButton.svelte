<script lang="ts">
	import { goto } from '$app/navigation';
	import { deleteMovie } from '#lib/graphql/movies.ts';
	import ConfirmDialog from '#lib/components/ConfirmDialog.svelte';
	import { GraphQLError } from '#lib/graphql/errors.ts';

	let { movie }: { movie: { id: string; title: string } } = $props();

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
			await deleteMovie(movie.id);
			await goto('/movies');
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
	title="Delete this movie?"
	message="“{movie.title}” and its artwork will be permanently deleted. This can't be undone."
	confirmLabel="Delete movie"
	{pending}
	{error}
	onConfirm={confirm}
	onCancel={cancel}
/>
