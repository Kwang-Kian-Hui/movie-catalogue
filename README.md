# Movie Catalogue
In this coding assignment, I am using seaweedfs as my s3 storage bucket for storing image files, postgres for my db. 

For backend I developed a gateway, catalogue-service to handle movie details and media-service to handle all uploads/downloads of images. 

For frontend I developed an app with a node server primarily to proxy /graphql requests to the GraphQL Gateway.


# Running the app

## Prerequisites
Ensure that no existing services are running on ports:
1) 5432 (Postgres)
2) 8333 (SeaweedFS S3 API, also used by the browser for image uplaod and download)
3) 9333 (SeaweedFS master)
4) 8888 (SeaweedFS filer UI and healthcheck)
5) 9091 (catalogue-service gRPC)
6) 9092 (media-service gRPC)
7) 8080 (API gateway GraphQL)
8) 3000 (Svelte Frontend)
9) Docker with docker compose is needed, nothing else needs to be installed to run.


## How to run
Run the following command in the repo root:
```
docker compose up -d --build
```
This will startup all required services (SeaweedFS and Postgres), followed by the artwork bucket creation with sample movie images being uploaded. Next, backend services(media-service and catalogue-service) starts and the catalogue service creates the db tables and loads some demo movie & person data. If you want to start from fresh, you can remove the volume using this command:
```
docker compose down -v 
```


## How to access services/apps
You can access the following services using their respective url:
http://localhost:8888/ - SeaweedFS filer UI
http://localhost:8080/graphiql - GraphiQL explorer
http://localhost:8080/graphql - GraphQL endpoint
http://localhost:3000/ - Frontend


## Trying the API
A [Bruno](https://www.usebruno.com/) collection with all GraphQL and gRPC requests is in `bruno/movie-catalogue-bruno-collection.yaml`. Import it into Bruno or open GraphiQL to try.


## Running the tests
Run the following command in the respective backend services(api-gateway, catalogue-service, media-service):
```
mvn clean test 
```
1) catalogue-service tests use Testcontainers with a real Postgres, so Docker needs to be running.
2) api-gateway tests run the GraphQL layer against fake gRPC services started in-process, so they need no network. I used fakes instead of mocks, so the tests read like the behaviour of the services

Frontend:
```
cd frontend/movie-catalogue
npm test
npm run test:coverage
```
1) The validation rules (movie, person and credit forms, search, uploads), the GraphQL clients, the error mapping and the page load functions are tested with vitest, including edge cases (boundary lengths, invalid dates, duplicates, not found vs service unavailable). Line coverage was about 97% when I last ran it.
2) I did not add browser or component tests (for example Playwright), because of the one week time limit. I moved the logic out of the components into plain TypeScript files so that the logic is the part that is tested, and I checked the components by hand.


# Project Resources

## Architecture
```mermaid
flowchart LR
    Browser([Browser])

    subgraph compose["docker compose"]
        Frontend["frontend<br/>SvelteKit node server<br/>:3000"]
        Gateway["api-gateway<br/>GraphQL<br/>:8080"]
        Catalogue["catalogue-service<br/>gRPC :9091"]
        Media["media-service<br/>gRPC :9092"]
        Postgres[("Postgres<br/>:5432")]
        SeaweedFS[("SeaweedFS S3<br/>:8333")]
        Init["seaweedfs-init<br/>creates the bucket and<br/>uploads sample images"]
    end

    Browser -->|"pages and /graphql"| Frontend
    Frontend -->|"GraphQL over HTTP"| Gateway
    Gateway -->|gRPC| Catalogue
    Gateway -->|gRPC| Media
    Catalogue -->|"SQL, Flyway migrations"| Postgres
    Media -->|"presigned urls, confirm, delete"| SeaweedFS
    Browser -.->|"artwork upload and download"| SeaweedFS
    Init -.->|"one-off setup"| SeaweedFS
```


## Artwork Upload Flow
```mermaid
sequenceDiagram
    actor User
    participant FE as Browser (SvelteKit app)
    participant GW as api-gateway
    participant MS as media-service
    participant S3 as SeaweedFS
    participant CS as catalogue-service

    User->>FE: choose an image
    FE->>FE: check type and size
    FE->>GW: request an upload url (content type)
    GW->>MS: create upload url
    MS-->>GW: artwork id and presigned url
    GW-->>FE: artwork id and upload url
    FE->>S3: PUT the image (progress shown)
    S3-->>FE: 200 OK

    User->>FE: save the movie
    FE->>GW: create movie (with artwork id)
    GW->>MS: confirm the upload
    GW->>CS: create movie
    CS-->>GW: saved movie
    GW-->>FE: movie id
```


## DB Schema
I have designed the db based on the following design rules:
1) A movie can only have 1 artwork 
2) A movie can have multiple genres
3) A movie can have multiple credits (persons with different roles)
4) A person can have different roles in different movies
5) The movie_art_id in movie table is not a foreign key, it is simply the id to retrieve the file from seaweedfs s3 storage


## Seed Data
The following data are loaded into the postgres db tables and images are uploaded into seaweedfs's movie-artwork bucket on startup:
1) On catalogue-service startup, flyway runs the db migrations scripts in:
```
backend/catalogue-service/src/main/resources/db/migration/V1__create_schema.sql
backend/catalogue-service/src/main/resources/db/migration/V2__seed_genres.sql
backend/catalogue-service/src/main/resources/db/seed/R__demo_data.sql
```
The first script creates the movie, genre, movie_genre, person and movie_credit db tables, along with their foreign key constraints and indexes. These indexes support lookups in reverse direction (e.g. get movies by genre, get credits by person).

The second script creates some preconfigured genres for movies in the app. As I am not implementing a CRUD for genres, I am preloading some at startup.

The third script loads some seed data in all the tables so that we have something to work with on startup. We do not need to manually upload on startup to start testing functionalities

The preloaded data follows these id formats just to facilitate easier testing:
10000000-0000-0000-0000-0000000000XX - movies
20000000-0000-0000-0000-0000000000XX - persons
30000000-0000-0000-0000-0000000000XX - genres
a0000000-0000-0000-0000-0000000000XX - artworks

2) Concurrently, when seaweedfs's container becomes "healthy", a script will trigger to create the s3 bucket called movie-artwork in seaweedfs, followed by a preloading of 10 movie images that I have included.


## Pages
In this section I have listed down the UI pages that I have developed with their respective functionalities


#### Landing Page (/)
This is the landing page that shows all the latest airing movies in a carousel, with a link to view all airing movies in the movies listing. There are also shortcuts to the movies listing and the cast and creators listing.


#### Movie Listings (/movies)
This shows all movies in pages and allows users to sort and filter through them. The selected sort, filters and page are kept in the url, so a filtered listing can be bookmarked or shared. An Add movie button takes users to the create movie page.

Sorts:
1) Release Date
2) Title
3) Date Added (ascending or descending)

Filters:
1) Movie Genre
2) Movie Status (airing/coming soon/cancelled/ended)


#### Movie Detail (/movies/{id})
This allows users to view the movie's artwork, details, genres, casts and creators. The cast is listed separately from the crew, and the crew is grouped by role. An edit button allows user to edit the movie, and a delete button (with a confirmation step) allows user to delete it.


#### Create/Update Movie Page (/movies/new and /movies/{id}/edit)
This allows users to create/update movies in the listing. Users will also be able to upload an image for the movie, with a progress bar while it uploads. The image type (JPEG, PNG or WebP) and size (up to 5 MB) are checked before the upload starts. To simplify things, I designed it to allow 1 movie to have 1 image tied to it.

For editing of existing movies, users can also manage the movie's cast and crew. They can add persons into the movie by searching for them and assigning a role(actor/director/writer/producer), change a role, or remove a person. A character name can be entered for actors. These changes are saved immediately and separately from the movie form, so the movie has to be created first before persons can be added to it.


#### Cast and Creators Listings (/people)
This allows users to browse their favourite casts and creators in pages, and filter them by role. An Add person button takes users to the create person page.


#### Person Detail (/people/{id})
This allows users to view the person's details and the films they are involved in, with the newest film first. An edit button allows user to edit the person, and a delete button (with a confirmation step) allows user to delete them. A person who is still credited in a movie cannot be deleted, and the user is shown the reason.


#### Create/Update Person Page (/people/new and /people/{id}/edit)
This allows users to create/update a person to be credited into a movie later on.


#### Search
A search box is available in the header of every page. It searches movies and persons by name and shows the matches as you type (grouped into movies and people). Pressing enter, or choosing "see all results", opens a results page (/search).


#### All pages
1) The layout is responsive and works on mobile
2) A progress bar shows at the top while a page is loading
3) Success messages are shown after creating, updating or deleting
4) Loading failures are shown with a retry button, and empty lists show a message instead of a blank page



# How AI tools were used
I used Claude (Sonnet 5.5) through this project to assist in the design and as a pair programming assistant


## What I used it for
I proposed the overall design which includes api-gateway, catalogue-service,  media-service, and SeaweedFS for images, then asked for its feedback. It gave suggestions with tradeoffs. One example is image upload flow, where it suggested uploading images directly from the browser with presigned urls or how to map gRPC errors to GraphQL errors.

For each piece of logic, I asked it to write the tests and to list the edge cases that I might not have thought of. I then decided which ones were worth keeping, ran them, and fixed the code or the test depending on which one was wrong. I used the coverage report to find gaps. I also used it to read stack traces and Docker, Maven and browser logs with it.

Whenever I asked Claude to generate something, I will also provide all the naming conventions, package layout, error handling, splitting of domains and any other additional context to ensure consistency within the project. Every change before being committed was also tested using bruno for gRPC and GraphQL requests with the whole stack using docker compose, and frontend UI testing.

I also got claude to generate the architecture diagram


# Future Work
1) Currently if the user uploads an image but does not save the movie, the image stays in the bucket. Possibly implement a schedule job to remove images not referenced by any movie after a preset time
2) Authentication and authorization with user access management. I would implement it with keycloak as my identity broker and integrate with external OAuth 2.0 or OIDC identity providers such as Google
3) Frontend end-to-end tests using playwright
4) The artwork bucket is currently public read for simplicity. A private bucket with signed download urls would be better
5) Currently the movies listing calls the media-service once for each image. Can be switched to batch call