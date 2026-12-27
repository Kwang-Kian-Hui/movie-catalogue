export interface GraphQLErrorResponse {
	message: string;
	path?: (string | number)[];
	extensions?: { code?: string; classification?: string };
}

const ERROR_MESSAGE_CODES = new Set([
	'INVALID_INPUT',
	'NOT_FOUND',
	'FAILED_PRECONDITION',
	'ALREADY_EXISTS'
]);

export class GraphQLError extends Error {
	readonly errors: GraphQLErrorResponse[];

	constructor(errors: GraphQLErrorResponse[]) {
		super(errors[0]?.message ?? 'Unknown error');
		this.name = 'GraphQLError';
		this.errors = errors;
	}

	get code(): string | undefined {
		return this.errors[0]?.extensions?.code;
	}

	get userMessage(): string {
		if (this.code && ERROR_MESSAGE_CODES.has(this.code)) {
			return this.errors[0].message;
		}
		if (this.code === 'SERVICE_UNAVAILABLE' || this.code === 'NETWORK_ERROR') {
			return 'The service is temporarily unavailable. Please try again.';
		}
		return 'Something went wrong. Please try again.';
	}
}