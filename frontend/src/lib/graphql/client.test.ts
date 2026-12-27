import { describe, expect, it, vi } from 'vitest';
import { gql } from './client';
import { GraphQLError } from './errors';

const jsonResponse = (body: unknown, status = 200) => Response.json(body, { status });

async function catchError(promise: Promise<unknown>): Promise<GraphQLError> {
	try {
		await promise;
	} catch (e) {
		return e as GraphQLError;
	}
	throw new Error('expected the promise to reject');
}

describe('gql', () => {
	it('should return the data on success', async () => {
		const fetchFn = vi.fn().mockResolvedValue(jsonResponse({ data: { genres: [{ id: '1' }] } }));

		const data = await gql<{ genres: { id: string }[] }>('{ genres { id } }', {}, fetchFn);

		expect(data.genres).toEqual([{ id: '1' }]);
	});

	it('should post the query and variables as json to /graphql', async () => {
		const fetchFn = vi.fn().mockResolvedValue(jsonResponse({ data: { ok: true } }));

		await gql('query($id: ID!) { movie(id: $id) { id } }', { id: 'm1' }, fetchFn);

		const [url, init] = fetchFn.mock.calls[0];
		expect(url).toBe('/graphql');
		expect(init.method).toBe('POST');
		expect(init.headers['content-type']).toBe('application/json');
		expect(JSON.parse(init.body)).toEqual({
			query: 'query($id: ID!) { movie(id: $id) { id } }',
			variables: { id: 'm1' }
		});
	});

	it('should throw the gateway errors even when partial data is returned', async () => {
		const fetchFn = vi.fn().mockResolvedValue(
			jsonResponse({
				data: { movie: null },
				errors: [{ message: 'movie not found', extensions: { code: 'NOT_FOUND' } }]
			})
		);

		const error = await catchError(gql('{ movie(id: "x") { id } }', {}, fetchFn));

		expect(error).toBeInstanceOf(GraphQLError);
		expect(error.code).toBe('NOT_FOUND');
		expect(error.userMessage).toBe('movie not found');
	});

	it('should keep every error when there are several', async () => {
		const fetchFn = vi.fn().mockResolvedValue(
			jsonResponse({
				errors: [
					{ message: 'first', extensions: { code: 'INVALID_INPUT' } },
					{ message: 'second', extensions: { code: 'NOT_FOUND' } }
				]
			})
		);

		const error = await catchError(gql('{ x }', {}, fetchFn));

		expect(error.errors).toHaveLength(2);
		expect(error.code).toBe('INVALID_INPUT');
	});

	it('should report a network failure', async () => {
		const fetchFn = vi.fn().mockRejectedValue(new TypeError('fetch failed'));
		const error = await catchError(gql('{ x }', {}, fetchFn));

		expect(error.code).toBe('NETWORK_ERROR');
	});

	it('should report a non json response', async () => {
		const fetchFn = vi
			.fn()
			.mockResolvedValue(new Response('<html>Bad gateway</html>', { status: 502 }));
		const error = await catchError(gql('{ x }', {}, fetchFn));

		expect(error.code).toBe('BAD_RESPONSE');
	});

	it('should report an error status without data or errors', async () => {
		const fetchFn = vi.fn().mockResolvedValue(jsonResponse({}, 500));
		const error = await catchError(gql('{ x }', {}, fetchFn));

		expect(error.code).toBe('BAD_RESPONSE');
	});

	it('should use the errors of a 502 from the proxy', async () => {
		const fetchFn = vi
			.fn()
			.mockResolvedValue(
				jsonResponse(
					{ errors: [{ message: 'unreachable', extensions: { code: 'SERVICE_UNAVAILABLE' } }] },
					502
				)
			);

		const error = await catchError(gql('{ x }', {}, fetchFn));
		expect(error.code).toBe('SERVICE_UNAVAILABLE');
	});
});
