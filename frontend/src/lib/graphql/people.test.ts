import { describe, expect, it, vi } from 'vitest';
import { fetchPeople, fetchPersonDetail, createPerson, updatePerson, deletePerson } from './people';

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

describe('createPerson', () => {
	it('should send the input and return the created id', async () => {
		const input = { name: 'Amy Adams', description: null };
		const fetchFn = vi
			.fn()
			.mockResolvedValue(Response.json({ data: { createPerson: { id: 'p1' } } }));

		const result = await createPerson(input, fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({ input });
		expect(result).toEqual({ id: 'p1' });
	});

	it('should surface INVALID_INPUT from the gateway', async () => {
		const body = { errors: [{ message: 'bad', extensions: { code: 'INVALID_INPUT' } }] };
		const fetchFn = vi.fn().mockResolvedValue(Response.json(body));

		await expect(createPerson({ name: '', description: null }, fetchFn)).rejects.toMatchObject({
			code: 'INVALID_INPUT'
		});
	});
});

describe('updatePerson', () => {
	it('should send the id separately from the input', async () => {
		const input = { name: 'Amy Adams', description: 'Actor.' };
		const fetchFn = vi
			.fn()
			.mockResolvedValue(Response.json({ data: { updatePerson: { id: 'p1' } } }));

		await updatePerson('p1', input, fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({ id: 'p1', input });
	});
});

describe('deletePerson', () => {
	it('should send the id', async () => {
		const fetchFn = vi.fn().mockResolvedValue(Response.json({ data: { deletePerson: 'p1' } }));

		await deletePerson('p1', fetchFn);

		const sent = JSON.parse(fetchFn.mock.calls[0][1].body);
		expect(sent.variables).toEqual({ id: 'p1' });
	});

	it('should treat NOT_FOUND as already deleted', async () => {
		const body = { errors: [{ message: 'gone', extensions: { code: 'NOT_FOUND' } }] };
		const fetchFn = vi.fn().mockResolvedValue(Response.json(body));

		await expect(deletePerson('p1', fetchFn)).resolves.toBeUndefined();
	});

	it('should surface FAILED_PRECONDITION when the person is still credited', async () => {
		const body = {
			errors: [{ message: 'Person has credits', extensions: { code: 'FAILED_PRECONDITION' } }]
		};
		const fetchFn = vi.fn().mockResolvedValue(Response.json(body));

		await expect(deletePerson('p1', fetchFn)).rejects.toMatchObject({
			code: 'FAILED_PRECONDITION'
		});
	});
});
