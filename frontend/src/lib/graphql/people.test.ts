import { describe, expect, it, vi } from 'vitest';
import { fetchPeople, fetchPersonDetail } from './people';

describe('fetchPeople', () => {
	it('should send the converted variables and return the page', async () => {
		const people = {
			items: [{ id: 'p1', name: 'Amy Adams' }],
			pageInfo: { page: 1, size: 24, totalItems: 30, totalPages: 2 }
		};
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: { people } }));

		const result = await fetchPeople({ page: 2, role: 'ACTOR' }, fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({ page: 1, size: 24, role: 'ACTOR' });
		expect(result).toEqual(people);
	});

	it('should throw a GraphQLError when the gateway is unavailable', async () => {
		const body = { errors: [{ message: 'down', extensions: { code: 'SERVICE_UNAVAILABLE' } }] };
		const fetchFn = vi.fn().mockResolvedValue(Response.json(body, { status: 200 }));

		await expect(fetchPeople({ page: 1, role: null }, fetchFn)).rejects.toMatchObject({
			code: 'SERVICE_UNAVAILABLE'
		});
	});
});

describe('fetchPersonDetail', () => {
	it('should send the id and return the person', async () => {
		const person = { id: 'p1', name: 'Amy Adams', description: null, credits: [] };
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: { person } }));

		const result = await fetchPersonDetail('p1', fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({ id: 'p1' });
		expect(result).toEqual(person);
	});

	it('should return null when the person does not exist', async () => {
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: { person: null } }));

		expect(await fetchPersonDetail('missing', fetchFn)).toBeNull();
	});
});
