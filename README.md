# Movie Catalogue
In this coding assignment, I am using seaweedfs as my s3 storage bucket for storing image files, postgres for my db. 

For backend I plan to develop a gateway, catalogue-service to handle movie details, media-service to handle all uploads and downloads of images. 

For frontend I plan to develop a single SPA app. For larger apps with more integration points and features, I might consider microfrontend architecture using module federation.

For this project I do not plan to implement any user access management as of now due to time considerations. But I would have used something like keycloak to be my identity broker and integrate with external OAuth 2.0 or OIDC identity providers such as Google.


## Prerequisites
Ensure that no existing services are running on ports:
1) 5432 (Postgres)
2) 8333 (SeaweedFS S3 API)
3) 9333 (SeaweedFS init container(master))
4) 8888 (SeaweedFS filer UI and healthcheck)
5) 9091 (catalogue-service gRPC)
6) 9092 (media-service gRPC)
7) 8080 (API gateway GraphQL)
8) 3000 (Svelte Frontend)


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
In this section I have listed down the UI pages that I plan to develop with their respective functionalities


#### Movie Listings (Landing Page)
This will be the landing page that shows all the latest airing movies in a carousel, followed by a movies listing that allows users to sort and filter through all movies. 

Sorts:
1) Release Date
2) Title
3) Date Added (ascending or descending)

Filters:
1) Movie Genre
2) Movie Status (airing/coming soon/cancelled/ended)


#### Movie Detail
This will allow users to view the movie's details, casts, creators, etc. An edit button will allow user to edit the movie.


#### Create/Update Movie Page
This will allow users to create/update movies in the listing. Users will also be able to upload an image for the movie. To simplify things, I am designing it to allow 1 movie to have 1 image tied to it. The user can add persons into the movie and assign a role(actor/director/writer/producer).

For editing of existing movies, a delete button will also be available to delete the listing.


#### Cast and Creators Listings
This will allow users to browse and search for their favourite casts and creators. 


#### Person Detail
This will allow users to view the person's details and films they are involved in.


#### Create/Update Person Page
This will allow users to create/update a person to be credited into a movie later on.


Search:
1) Name 

Sorts:
1) Name
2) Birth date