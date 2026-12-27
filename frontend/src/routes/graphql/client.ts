import { GraphQLError, type GraphQLErrorResponse } from './errors';

export type GraphQLVariables = Record<string, unknown>;

interface GraphQLResponse<T> {
	data?: T | null;
	errors?: GraphQLErrorResponse[];
}

function failure(message: string, code: string): GraphQLError {
	return new GraphQLError([{ message, extensions: { code } }]);
}

export async function gql<T>(
	query: string,
	variables: GraphQLVariables = {},
	fetchFn: typeof fetch = fetch
): Promise<T> {
	let response: Response;
	try {
		response = await fetchFn('/graphql', {
			method: 'POST',
			headers: { 'content-type': 'application/json', accept: 'application/json' },
			body: JSON.stringify({ query, variables })
		});
	} catch {
		throw failure('Could not reach the server', 'NETWORK_ERROR');
	}
    
	let body: GraphQLResponse<T>;
	try {
		body = await response.json();
	} catch {
		throw failure(`Unexpected response from the server (${response.status})`, 'BAD_RESPONSE');
	}

	if (body.errors?.length) {
		throw new GraphQLError(body.errors);
	}
	if (!response.ok || body.data == null) {
		throw failure(`Unexpected response from the server (${response.status})`, 'BAD_RESPONSE');
	}

	return body.data;
}
