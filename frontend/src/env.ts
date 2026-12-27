import { defineEnvVars } from '@sveltejs/kit/env';

export const variables = defineEnvVars({
	GATEWAY_URL: {
		schema: (value) => (value ? String(value) : 'http://localhost:8080/graphql')
	}
});