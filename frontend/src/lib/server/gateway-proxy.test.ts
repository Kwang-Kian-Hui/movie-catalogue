import { describe, expect, it, vi } from 'vitest';
import { forwardToGateway } from './gateway-proxy';

vi.mock('$env/dynamic/private', () => ({
	env: { GATEWAY_URL: 'http://gateway.test/graphql' }
}));

describe('forwardToGateway', () => {
	it('should forward the body to the configured gateway as json', async () => {
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: { ok: true } }));
		await forwardToGateway('{"query":"{ genres { id } }"}', fetchFn);
		const [url, init] = fetchFn.mock.calls[0];

		expect(url).toBe('http://gateway.test/graphql');
		expect(init.method).toBe('POST');
		expect(init.headers['content-type']).toBe('application/json');
		expect(init.body).toBe('{"query":"{ genres { id } }"}');
	});

	it('should return the gateway response unchanged', async () => {
		const fetchFn = vi
			.fn()
			.mockResolvedValue(Response.json({ data: { ok: true } }, { status: 200 }));
		const response = await forwardToGateway('{}', fetchFn);

		expect(response.status).toBe(200);
		expect(await response.json()).toEqual({ data: { ok: true } });
		expect(response.headers.get('content-type')).toContain('application/json');
	});

	it('should pass graphql errors through', async () => {
		const body = {
			data: null,
			errors: [{ message: 'movie not found', extensions: { code: 'NOT_FOUND' } }]
		};
		const fetchFn = vi.fn().mockResolvedValue(Response.json(body));
		const response = await forwardToGateway('{}', fetchFn);

		expect(await response.json()).toEqual(body);
	});

	it('should keep the status of a failed gateway response', async () => {
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ errors: [] }, { status: 400 }));
		const response = await forwardToGateway('{}', fetchFn);

		expect(response.status).toBe(400);
	});

	it('should answer 502 with a graphql error when the gateway is unreachable', async () => {
		const fetchFn = vi.fn().mockRejectedValue(new TypeError('fetch failed'));
		const response = await forwardToGateway('{}', fetchFn);

		expect(response.status).toBe(502);
		const body = await response.json();
		expect(body.errors[0].extensions.code).toBe('SERVICE_UNAVAILABLE');
	});

	it('should fall back to localhost when GATEWAY_URL is not set', async () => {
		vi.resetModules();
		vi.doMock('$env/dynamic/private', () => ({ env: {} }));
		const { forwardToGateway: forwardWithDefault } = await import('./gateway-proxy');
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: {} }));
		await forwardWithDefault('{}', fetchFn);

		expect(fetchFn.mock.calls[0][0]).toBe('http://localhost:8080/graphql');
	});
});
