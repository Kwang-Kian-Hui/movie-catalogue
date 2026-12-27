import { gql } from '#lib/graphql/client.ts';
import { toQueryVariables, type MovieListState } from '#lib/movie-list.ts';
import type { Genre, MovieDetail, MovieInput, MoviePage, MovieSummary } from '#lib/types/movie.ts';
import { GraphQLError } from '#lib/graphql/errors.ts';

const GENRES_QUERY = `
	query Genres {
		genres { id name }
	}
`;

const MOVIES_QUERY = `
	query Movies(
		$page: Int!
		$sortField: MovieSortField!
		$sortDirection: SortDirection!
		$genreId: ID
		$status: MovieStatus
	) {
		movies(
			page: $page
			sortField: $sortField
			sortDirection: $sortDirection
			genreId: $genreId
			status: $status
		) {
			items { id title status releaseDate duration artUrl genres { id name } }
			pageInfo { page size totalItems totalPages }
		}
	}
`;

const MOVIE_DETAIL_QUERY = `
	query MovieDetail($id: ID!) {
		movie(id: $id) {
			id
			title
			description
			releaseDate
			duration
			status
			artUrl
            movieArtId
			genres { id name }
			credits {
				id
				role
				characterName
				person { id name }
			}
		}
	}
`;

const CREATE_MOVIE_MUTATION = `
	mutation CreateMovie($input: MovieInput!) {
		createMovie(input: $input) { id }
	}
`;

const UPDATE_MOVIE_MUTATION = `
	mutation UpdateMovie($id: ID!, $input: MovieInput!) {
		updateMovie(id: $id, input: $input) { id }
	}
`;

const DELETE_MOVIE_MUTATION = `
	mutation DeleteMovie($id: ID!) {
		deleteMovie(id: $id)
	}
`;

const AIRING_NOW: MovieListState = { page: 1, sort: 'newest', genreId: null, status: 'AIRING' };
export type DeleteMovieOutcome = 'deleted' | 'already-gone';

export async function fetchGenres(fetchFn: typeof fetch): Promise<Genre[]> {
	const data = await gql<{ genres: Genre[] }>(GENRES_QUERY, {}, fetchFn);
	return data.genres;
}

export async function fetchMovies(
	state: MovieListState,
	fetchFn: typeof fetch
): Promise<MoviePage> {
	const data = await gql<{ movies: MoviePage }>(MOVIES_QUERY, toQueryVariables(state), fetchFn);
	return data.movies;
}

export async function fetchAiringMovies(fetchFn: typeof fetch): Promise<MovieSummary[]> {
	const page = await fetchMovies(AIRING_NOW, fetchFn);
	return page.items;
}

export async function fetchMovieDetail(
	id: string,
	fetchFn: typeof fetch
): Promise<MovieDetail | null> {
	const data = await gql<{ movie: MovieDetail | null }>(MOVIE_DETAIL_QUERY, { id }, fetchFn);
	return data.movie;
}

export async function createMovie(
	input: MovieInput,
	fetchFn: typeof fetch = fetch
): Promise<{ id: string }> {
	const data = await gql<{ createMovie: { id: string } }>(
		CREATE_MOVIE_MUTATION,
		{ input },
		fetchFn
	);
	return data.createMovie;
}

export async function updateMovie(
	id: string,
	input: MovieInput,
	fetchFn: typeof fetch = fetch
): Promise<{ id: string }> {
	const data = await gql<{ updateMovie: { id: string } }>(
		UPDATE_MOVIE_MUTATION,
		{ id, input },
		fetchFn
	);
	return data.updateMovie;
}

export async function deleteMovie(
	id: string,
	fetchFn: typeof fetch = fetch
): Promise<DeleteMovieOutcome> {
	try {
		await gql<{ deleteMovie: string }>(DELETE_MOVIE_MUTATION, { id }, fetchFn);
		return 'deleted';
	} catch (e) {
		if (e instanceof GraphQLError && e.code === 'NOT_FOUND') return 'already-gone';
		throw e;
	}
}
