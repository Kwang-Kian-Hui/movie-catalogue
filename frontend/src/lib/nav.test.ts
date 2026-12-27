import { describe, expect, it } from 'vitest';
import { isActivePath } from './nav';

describe('isActivePath', () => {
	it('should match the exact path', () => {
		expect(isActivePath('/movies', '/movies')).toBe(true);
	});

	it('should match nested pages', () => {
		expect(isActivePath('/movies/123', '/movies')).toBe(true);
	});

	it('should match a trailing slash', () => {
		expect(isActivePath('/movies/', '/movies')).toBe(true);
	});

	it('should not match a path that only shares a prefix', () => {
		expect(isActivePath('/movies-archive', '/movies')).toBe(false);
	});

	it('should not match a different section', () => {
		expect(isActivePath('/people', '/movies')).toBe(false);
	});

	it('should match the root only on the exact root', () => {
		expect(isActivePath('/', '/')).toBe(true);
		expect(isActivePath('/movies', '/')).toBe(false);
	});
});
