import { vi, type Mock } from 'vitest';

type GatewayRequest = { query: string; variables: Record<string, unknown> };

export function gatewayReturning(data: unknown): Mock {
	return vi.fn().mockImplementation(async () => Response.json({ data }));
}

export function gatewayFailingWith(code: string, message = 'The gateway reported an error'): Mock {
	return vi
		.fn()
		.mockImplementation(async () => Response.json({ errors: [{ message, extensions: { code } }] }));
}

export function gatewayUnreachable(): Mock {
	return vi.fn().mockRejectedValue(new TypeError('Failed to fetch'));
}

export function firstRequestVariables(fetchFn: Mock): unknown {
	return JSON.parse(fetchFn.mock.calls[0][1].body).variables;
}

function parseRequest(init: { body?: unknown } | undefined): GatewayRequest {
	const body = JSON.parse(String(init?.body));
	return { query: body.query, variables: body.variables ?? {} };
}

export function gatewayWith(handler: (request: GatewayRequest) => unknown): Mock {
	return vi.fn(async (_input: unknown, init?: { body?: unknown }) =>
		Response.json(handler(parseRequest(init)))
	);
}

export function sentRequests(fetchFn: Mock): GatewayRequest[] {
	return fetchFn.mock.calls.map(([, init]) => parseRequest(init));
}
