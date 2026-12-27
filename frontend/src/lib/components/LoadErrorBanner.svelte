<script lang="ts">
	import { refreshAll } from '$app/navigation';

	let { message }: { message: string } = $props();
</script>

<div
	role="alert"
	class="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-800"
>
	<span>{message}</span>
	<button type="button" class="btn btn-secondary" onclick={() => refreshAll()}>Try again</button>
</div>
