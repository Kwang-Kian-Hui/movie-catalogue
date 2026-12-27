import { describe, expect, it } from 'vitest';
import { gatewayFailingWith, gatewayReturning, gatewayUnreachable } from '#lib/tests/gateway.ts';
import { load } from './+page';

const event = (fetchFn: unknown) => ({ fetch: fetchFn, params: { id: 'p1' } }) as never;

describe('edit person load', () => {
	it('should return the person', async () => {
		const person = { id: 'p1', name: 'Amy Adams', bio: null, credits: [] };
		const fetchFn = gatewayReturning({ person });

		expect(await load(event(fetchFn))).toEqual({ person });
	});

	it('should respond 404 when the person does not exist', async () => {
		const fetchFn = gatewayReturning({ person: null });

		await expect(load(event(fetchFn))).rejects.toMatchObject({ status: 404 });
	});

	it('should respond 404 when the gateway reports NOT_FOUND', async () => {
		const fetchFn = gatewayFailingWith('NOT_FOUND');

		await expect(load(event(fetchFn))).rejects.toMatchObject({ status: 404 });
	});

	it('should respond 503 for other gateway errors', async () => {
		const fetchFn = gatewayFailingWith('INTERNAL');

		await expect(load(event(fetchFn))).rejects.toMatchObject({ status: 503 });
	});

	it('should respond 503 when the gateway is unreachable', async () => {
		await expect(load(event(gatewayUnreachable()))).rejects.toMatchObject({ status: 503 });
	});
});
