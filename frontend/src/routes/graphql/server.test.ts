import { describe, expect, it, vi } from 'vitest';
import { POST } from './+server';

vi.mock('$app/env/private', () => ({ GATEWAY_URL: 'http://gateway.test/graphql' }));

const body = '{"query":"{ genres { id } }"}';

function requestWith(payload: string) {
	return new Request('http://localhost/graphql', { method: 'POST', body: payload });
}

describe('POST /graphql', () => {
	it('should forward the request body to the gateway and return its answer', async () => {
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: { genres: [] } }));

		const response = await POST({ request: requestWith(body), fetch: fetchFn } as never);

		expect(fetchFn.mock.calls[0][0]).toBe('http://gateway.test/graphql');
		expect(fetchFn.mock.calls[0][1].body).toBe(body);
		expect(await response.json()).toEqual({ data: { genres: [] } });
	});

	it('should answer 502 with a SERVICE_UNAVAILABLE error when the gateway is unreachable', async () => {
		const fetchFn = vi.fn().mockRejectedValue(new TypeError('connect ECONNREFUSED'));

		const response = await POST({ request: requestWith(body), fetch: fetchFn } as never);

		expect(response.status).toBe(502);
		expect(await response.json()).toMatchObject({
			errors: [{ extensions: { code: 'SERVICE_UNAVAILABLE' } }]
		});
	});
});
