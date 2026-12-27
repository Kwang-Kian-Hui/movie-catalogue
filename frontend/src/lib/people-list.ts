export const PEOPLE_ROLES = ['ACTOR', 'DIRECTOR', 'WRITER', 'PRODUCER'] as const;
export const PEOPLE_PAGE_SIZE = 24;

export type PeopleRole = (typeof PEOPLE_ROLES)[number];

export type PeopleListState = {
	page: number;
	role: PeopleRole | null;
};

function isPeopleRole(value: string | null): value is PeopleRole {
	return value !== null && (PEOPLE_ROLES as readonly string[]).includes(value);
}

export function parsePeopleListState(params: URLSearchParams): PeopleListState {
	const rawPage = Number(params.get('page'));
	const page = Number.isInteger(rawPage) && rawPage >= 1 ? rawPage : 1;

	const rawRole = params.get('role');
	const role = isPeopleRole(rawRole) ? rawRole : null;

	return { page, role };
}

export function toPeopleSearchParams(state: PeopleListState): URLSearchParams {
	const params = new URLSearchParams();
	if (state.page > 1) params.set('page', String(state.page));
	if (state.role) params.set('role', state.role);
	return params;
}

export function toPeopleQueryVariables(state: PeopleListState) {
	return { page: state.page - 1, size: PEOPLE_PAGE_SIZE, role: state.role };
}
