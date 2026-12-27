import { error } from '@sveltejs/kit';
import type { GraphQLError } from './errors';

const NOT_FOUND_CODES = ['NOT_FOUND', 'INVALID_INPUT'];

export function throwLoadError(e: GraphQLError, notFoundMessage: string): never {
	if (e.code !== undefined && NOT_FOUND_CODES.includes(e.code)) {
		error(404, notFoundMessage);
	}
	error(503, e.userMessage);
}
