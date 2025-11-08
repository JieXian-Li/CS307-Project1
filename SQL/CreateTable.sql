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
    AuthorName varchar not null ,
    Gender varchar not null ,
    Age integer check( (Age is not null)and (Age>=0)),
    Followers integer,
    Following integer
);

create table USER_FOllOWING(
    AuthorId integer  ,
    FollowingId integer  ,
    foreign key (AuthorId) references USERS(AuthorId),
    foreign key (FollowingId) references USERS(AuthorId),
    primary key (AuthorId,FollowingId)
);

create table USER_FOLLOWERS(
    AuthorId integer  ,
    FollowerId integer  ,
    foreign key (AuthorId) references USERS(AuthorId),
    foreign key (FollowerId) references USERS(AuthorId),
    primary key (AuthorId,FollowerId)
);

create table RECIPES (
    RecipeId integer primary key ,
    Name varchar not null ,
    AuthorId integer,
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
    KeyWord varchar not null ,
    foreign key (RecipeId) references RECIPES(RecipeId),
    primary key (RecipeId,KeyWord)
);

create table RECIPE_INGREDIENTS(
    RecipeId integer ,
    IngredientPart varchar not null ,
    foreign key (RecipeId) references RECIPES(RecipeId),
    primary key (RecipeId,IngredientPart)
);

create table RECIPE_NUTRITION(
    RecipeId integer primary key ,
    Calories numeric not null ,
    FatContent numeric not null ,
    SaturatedFatContent numeric  check ( (SaturatedFatContent<=FatContent) and (SaturatedFatContent is not null) ),
    CholesterolContent numeric not null ,
    SodiumContent numeric not null ,
    CarbohydrateContent numeric not null ,
    FiberContent numeric not null ,
    SugarContent numeric not null ,
    ProteinContent numeric not null ,
    foreign key (RecipeId) references RECIPES(RecipeId)
);

create table RECIPE_DESCRIPTIONS(
    RecipeId integer primary key ,
    Description varchar ,
    RecipeServings integer not null ,
    RecipeYields numeric not null ,
    RecipeCategory varchar not null ,
    DataPublished date not null ,
    AggregatedRating numeric not null,
    ReviewCount numeric not null,
    foreign key (RecipeId) references RECIPES(RecipeId)
);

create table RECIPE_INSTRUCTIONS(
    RecipeId integer ,
    Step integer,
    RecipeInstrutions varchar not null ,
    foreign key (RecipeId) references RECIPES(RecipeId),
    primary key (RecipeId,RecipeInstrutions)
);

create table RECIPE_TIMES(
    RecipeId integer primary key ,
    CookTime numeric not null ,
    PrepTime numeric not null ,
    TotilTime numeric not null ,
    foreign key (RecipeId) references RECIPES(RecipeId)
);

create table REVIEWS(
    ReviewId integer primary key ,
    RecipeId integer not null ,
    AuthorId integer not null ,
    Rating numeric not null ,
    Review varchar ,
    DataSubmitted date not null ,
    DataModified date not null ,
    foreign key (RecipeId) references RECIPES(RecipeId),
    foreign key (AuthorId) references USERS(AuthorId)
);

create table USER_LIKES_REVIEWS(
    ReviewId integer ,
    LikeReviewAuthor integer ,
    foreign key (ReviewId) references REVIEWS(ReviewId),
    foreign key (LikeReviewAuthor) references  USERS(AuthorId),
    primary key (ReviewId,LikeReviewAuthor)
);




