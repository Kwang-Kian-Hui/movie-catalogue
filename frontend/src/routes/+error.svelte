<script lang="ts">
	import { page } from '$app/state';
</script>

<section class="py-16 text-center">
	<h1 class="text-2xl font-semibold">{page.status}</h1>
	<p class="mt-2 text-slate-600">{page.error?.message}</p>
	<a href="/" class="btn btn-secondary mt-6">Back to home</a>
</section>
