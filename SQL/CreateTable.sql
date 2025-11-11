DROP TABLE IF EXISTS recipe_keywords      CASCADE;
DROP TABLE IF EXISTS recipe_ingredients   CASCADE;
DROP TABLE IF EXISTS recipe_nutrition     CASCADE;
DROP TABLE IF EXISTS recipe_descriptions  CASCADE;
DROP TABLE IF EXISTS recipe_favorite      CASCADE;
DROP TABLE IF EXISTS recipe_times         CASCADE;
DROP TABLE IF EXISTS reviews              CASCADE;
DROP TABLE IF EXISTS recipes              CASCADE;
DROP TABLE IF EXISTS users                CASCADE;
DROP TABLE IF EXISTS user_likes_reviews  CASCADE;
DROP TABLE IF EXISTS user_followers      CASCADE;
DROP TABLE IF EXISTS user_following      CASCADE;
DROP TABLE IF EXISTS recipe_instructions CASCADE ;


create table USERS(
    AuthorId integer primary key,
    AuthorName varchar  ,
    Gender varchar ,
    Age integer check(Age>=0),
    Followers integer,
    Following integer
);

create table USER_FOllOWING(
    AuthorId integer  ,
    FollowingId integer  ,
    foreign key (AuthorId) references USERS(AuthorId) deferrable initially deferred,
    foreign key (FollowingId) references USERS(AuthorId) deferrable initially deferred,
    primary key (AuthorId,FollowingId)
);

create table USER_FOLLOWERS(
    AuthorId integer  ,
    FollowerId integer  ,
    foreign key (AuthorId) references USERS(AuthorId) deferrable initially deferred,
    foreign key (FollowerId) references USERS(AuthorId) deferrable initially deferred,
    primary key (AuthorId,FollowerId)
);

create table RECIPES (
    RecipeId integer primary key ,
    Name varchar  ,
    AuthorId integer ,
    AuthorName varchar,
    foreign key (AuthorId) references USERS(AuthorId)
);

create table RECIPE_FAVORITE(
    RecipeId integer ,
    FavoriteUsers integer,
    foreign key (RecipeId) references RECIPES(RecipeId),
    foreign key (FavoriteUsers) references USERS(AuthorId),
    primary key (RecipeId,FavoriteUsers)
);

create table RECIPE_KEYWORDS(
    RecipeId integer  ,
    KeyWord varchar  ,
    Sequence integer ,
    foreign key (RecipeId) references RECIPES(RecipeId),
    primary key (RecipeId,Sequence)
);

create table RECIPE_INGREDIENTS(
    RecipeId integer ,
    IngredientPart varchar ,
    Sequence integer,
    foreign key (RecipeId) references RECIPES(RecipeId),
    primary key (RecipeId,Sequence)
);

create table RECIPE_NUTRITION(
    RecipeId integer primary key ,
    Calories numeric  ,
    FatContent numeric  ,
    SaturatedFatContent numeric ,
    CholesterolContent numeric  ,
    SodiumContent numeric  ,
    CarbohydrateContent numeric  ,
    FiberContent numeric  ,
    SugarContent numeric  ,
    ProteinContent numeric  ,
    foreign key (RecipeId) references RECIPES(RecipeId)
);

create table RECIPE_DESCRIPTIONS(
    RecipeId integer primary key ,
    Description varchar ,
    RecipeServings integer  ,
    RecipeYields numeric  ,
    RecipeCategory varchar  ,
    DataPublished varchar  ,
    AggregatedRating numeric ,
    ReviewCount numeric ,
    foreign key (RecipeId) references RECIPES(RecipeId)
);

create table RECIPE_INSTRUCTIONS(
    RecipeId integer ,
    Step integer,
    RecipeInstrutions varchar  ,
    foreign key (RecipeId) references RECIPES(RecipeId),
    primary key (RecipeId,Step)
);

create table RECIPE_TIMES(
    RecipeId integer primary key ,
    CookTime varchar  ,
    PrepTime varchar  ,
    TotalTime varchar  ,
    foreign key (RecipeId) references RECIPES(RecipeId)
);

create table REVIEWS(
    ReviewId integer primary key ,
    RecipeId integer ,
    AuthorId integer ,
    AuthorName varchar,
    Rating numeric  ,
    Review varchar ,
    DataSubmitted varchar  ,
    DataModified varchar  ,
    foreign key (RecipeId) references RECIPES(RecipeId),
    foreign key (AuthorId) references USERS(AuthorId)
);
create table USER_LIKES_REVIEWS(
    ReviewId integer ,
    LikeReviewAuthor integer ,
    foreign key (ReviewId) references REVIEWS(ReviewId) deferrable initially deferred,
    foreign key (LikeReviewAuthor) references  USERS(AuthorId),
    primary key (ReviewId,LikeReviewAuthor)
);



