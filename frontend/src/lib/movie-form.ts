import type { MovieDetail, MovieInput } from '#lib/types/movie.ts';

export const MOVIE_STATUSES = ['COMING_SOON', 'AIRING', 'ENDED'] as const;
export const TITLE_MAX_LENGTH = 255;
export const DESCRIPTION_MAX_LENGTH = 2000;
export const DURATION_MAX_MINUTES = 1000;

export type MovieFormValues = {
	title: string;
	description: string;
	releaseDate: string;
	duration: string;
	status: string;
	genreIds: string[];
};

export type MovieFormField = 'title' | 'releaseDate' | 'duration' | 'status' | 'description';
export type MovieFormErrors = Partial<Record<MovieFormField, string>>;

const FIELD_ORDER: MovieFormField[] = [
	'title',
	'releaseDate',
	'duration',
	'status',
	'description'
];

export const EMPTY_MOVIE_FORM: MovieFormValues = {
	title: '',
	description: '',
	releaseDate: '',
	duration: '',
	status: '',
	genreIds: []
};

function isValidIsoDate(value: string): boolean {
	if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;

	const parsed = new Date(`${value}T00:00:00Z`);
	return !Number.isNaN(parsed.getTime()) && parsed.toISOString().slice(0, 10) === value;
}

export function validateMovieForm(values: MovieFormValues): MovieFormErrors {
	const errors: MovieFormErrors = {};

	const title = values.title.trim();
	if (title === '') {
		errors.title = 'Title is required.';
	} else if (title.length > TITLE_MAX_LENGTH) {
		errors.title = `Title must be ${TITLE_MAX_LENGTH} characters or fewer.`;
	}

	if (values.releaseDate === '') {
		errors.releaseDate = 'Release date is required.';
	} else if (!isValidIsoDate(values.releaseDate)) {
		errors.releaseDate = 'Enter a valid date.';
	}

	const duration = values.duration.trim();
	if (duration === '') {
		errors.duration = 'Duration is required.';
	} else if (
		!/^\d+$/.test(duration) ||
		Number(duration) < 1 ||
		Number(duration) > DURATION_MAX_MINUTES
	) {
		errors.duration = `Duration must be a whole number of minutes between 1 and ${DURATION_MAX_MINUTES}.`;
	}

	if (!(MOVIE_STATUSES as readonly string[]).includes(values.status)) {
		errors.status = 'Choose a status.';
	}

	if (values.description.trim().length > DESCRIPTION_MAX_LENGTH) {
		errors.description = `Description must be ${DESCRIPTION_MAX_LENGTH} characters or fewer.`;
	}

	return errors;
}

export function firstInvalidField(errors: MovieFormErrors): MovieFormField | null {
	return FIELD_ORDER.find((field) => errors[field] !== undefined) ?? null;
}

export function toMovieInput(values: MovieFormValues, movieArtId: string | null): MovieInput {
	const description = values.description.trim();

	return {
		title: values.title.trim(),
		description: description === '' ? null : description,
		releaseDate: values.releaseDate,
		duration: Number(values.duration.trim()),
		status: values.status,
		genreIds: values.genreIds,
		movieArtId
	};
}

export function toFormValues(
	movie: Pick<
		MovieDetail,
		'title' | 'description' | 'releaseDate' | 'duration' | 'status' | 'genres'
	>
): MovieFormValues {
	return {
		title: movie.title,
		description: movie.description ?? '',
		releaseDate: movie.releaseDate?.slice(0, 10) ?? '',
		duration: String(movie.duration),
		status: movie.status,
		genreIds: movie.genres.map((genre) => genre.id)
	};
}
