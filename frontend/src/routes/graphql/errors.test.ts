import { describe, expect, it } from 'vitest';
import { GraphQLError } from './errors';

const error = (code: string | undefined, message = 'server message') =>
	new GraphQLError([{ message, extensions: { code } }]);

describe('GraphQLError', () => {
	it('should expose the code of the first error', () => {
		expect(error('NOT_FOUND').code).toBe('NOT_FOUND');
	});

	it('should have no code when the error has no extensions', () => {
		expect(new GraphQLError([{ message: 'oops' }]).code).toBeUndefined();
	});

	it.each(['INVALID_INPUT', 'NOT_FOUND', 'FAILED_PRECONDITION', 'ALREADY_EXISTS'])(
		'should show the server message for %s',
		(code) => {
			expect(error(code, 'person is still credited').userMessage).toBe('person is still credited');
		}
	);

	it.each(['SERVICE_UNAVAILABLE', 'NETWORK_ERROR'])(
		'should show a retry message for %s',
		(code) => {
			expect(error(code).userMessage).toBe(
				'The service is temporarily unavailable. Please try again.'
			);
		}
	);

	it('should hide internal details for other codes', () => {
		expect(error('INTERNAL', 'NullPointerException').userMessage).toBe(
			'Something went wrong. Please try again.'
		);
	});

	it('should hide internal details when there is no code', () => {
		expect(new GraphQLError([{ message: 'stack trace here' }]).userMessage).toBe(
			'Something went wrong. Please try again.'
		);
	});
});
