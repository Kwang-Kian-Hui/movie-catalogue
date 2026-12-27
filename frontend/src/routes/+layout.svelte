<script lang="ts">
	import './layout.css';
	import { page } from '$app/state';
	import { isActivePath } from '#lib/nav.ts';
	import SearchBox from '#lib/components/SearchBox.svelte';
	import { navigating } from '$app/state';
	import Toaster from '#lib/components/Toaster.svelte';

	let showProgress = $state(false);
	let { children } = $props();
	const links = [
		{ href: '/movies', label: 'Movies' },
		{ href: '/people', label: 'Cast and creators' }
	];
	let menuOpen = $state(false);

	$effect(() => {
		if (!navigating.to) {
			showProgress = false;
			return;
		}
		const timer = setTimeout(() => (showProgress = true), 150);
		return () => clearTimeout(timer);
	});
</script>

<svelte:head>
	<title>Movie Catalogue</title>
</svelte:head>

{#if showProgress}
	<div
		role="progressbar"
		aria-label="Loading page"
		class="fixed inset-x-0 top-0 z-50 h-1 overflow-hidden bg-brand-100"
	>
		<div
			class="h-full w-1/3 animate-progress bg-brand-600 motion-reduce:w-full motion-reduce:animate-none"
		></div>
	</div>
{/if}

<a
	href="#main"
	class="sr-only rounded-md bg-white px-3 py-2 focus:not-sr-only focus:absolute focus:top-2 focus:left-2"
>
	Skip to content
</a>

<div class="flex min-h-screen flex-col bg-slate-50 text-slate-900">
	<header class="border-b border-slate-200 bg-white">
		<div class="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-3 px-4 py-3">
			<a href="/" class="text-lg font-semibold text-brand-700">Movie Catalogue</a>

			<button
				type="button"
				class="btn btn-secondary md:hidden"
				aria-expanded={menuOpen}
				aria-controls="main-nav"
				onclick={() => (menuOpen = !menuOpen)}
			>
				Menu
			</button>

			<nav
				id="main-nav"
				aria-label="Main"
				class="w-full flex-col gap-1 md:flex md:w-auto md:flex-row md:gap-2 {menuOpen
					? 'flex'
					: 'hidden'}"
			>
				{#each links as link (link.href)}
					{@const active = isActivePath(page.url.pathname, link.href)}
					<a
						href={link.href}
						aria-current={active ? 'page' : undefined}
						class="rounded-md px-3 py-2 text-sm font-medium {active
							? 'bg-brand-50 text-brand-700'
							: 'text-slate-600 hover:bg-slate-100'}"
						onclick={() => (menuOpen = false)}
					>
						{link.label}
					</a>
				{/each}
			</nav>
			<div class="order-last w-full sm:order-none sm:w-72">
				<SearchBox />
			</div>
		</div>
	</header>

	<main id="main" class="mx-auto w-full max-w-6xl flex-1 px-4 py-6">
		{@render children()}
	</main>

	<footer class="border-t border-slate-200 bg-white py-4 text-center text-sm text-slate-500">
		Movie Catalogue
	</footer>
</div>

<Toaster />
