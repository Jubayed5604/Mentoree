# Mentoree

Mentoree is an Android app where students find mentors, share posts and notes, and chat one to one.
It is written in Java and uses Firebase (Authentication, Realtime Database and Storage).

## Features

- **Accounts**: sign up, log in (stays signed in), and reset a forgotten password by email.
- **Home feed**: everyone's posts, newest first, with pull to refresh.
- **Posts**: text, a photo and a PDF in the same post; like, dislike and comment; delete your own.
- **Profiles**: cover and profile photo, about, education, workplace, city, contact, links and skills.
- **Mentors**: add or remove anyone as a mentor and see your mentor list.
- **Search**: find people by name or by skill.
- **Messages**: one-to-one chat and an inbox of your conversations.

## Project layout

```
app/src/main/java/com/example/estudy/
  MainActivity            splash video, then login or home
  LoginActivity           sign in with Firebase Authentication
  RegisterActivity        create an account
  ForgotPasswordActivity  password reset email
  HomeActivity            feed (bottom navigation tab)
  MentorsActivity         my mentors (tab)
  MyPostsActivity         write a post, manage my posts (tab)
  SearchActivity          search by name or skill (tab)
  ProfileActivity         my profile (tab) and other people's profiles
  EditProfileActivity     edit details and skills
  CommentsActivity        comments on a post
  ChatActivity            one-to-one chat
  InboxActivity           list of conversations
  PostAdapter, PeopleAdapter   shared list rows
  Db, Session, UserCache, Images, TimeFormat, Ui, Mentors, PostActions   helpers
firebase/
  database.rules.json     suggested Realtime Database rules
  storage.rules           suggested Storage rules
```

## Building

1. Open the project in Android Studio (Koala or newer) and let Gradle sync.
2. Keep `app/google-services.json` from your Firebase project.
3. In the Firebase console, make sure **Authentication → Sign-in method → Email/Password** is enabled.
4. Run the `app` configuration on a device or emulator (Android 7.0, API 24, or newer).

## Firebase security rules

The files in `firebase/` require users to be signed in before they can read or write anything.
Publish them from the Firebase console (Realtime Database → Rules, Storage → Rules) or with the
Firebase CLI. They also add the indexes the app uses for sorting posts and comments.

## Database layout

The layout of the Realtime Database is unchanged from earlier versions, so existing data keeps working:

```
Users/{email key}/RegistrationPageInformation   name, email, phone, profilePictureUrl, coverPhotoUrl
Users/{email key}/Information                   about_me, edu, workPlace, current_city, homeTown, contact, social_links
Users/{email key}/Skills/{skill}                description
SearchALL/{name}/{email key}                    Name, Email
SearchALL/Skill/{skill}/{email key}             Email, Name, skillName
posts/Time/{postId}                             the feed
posts/Email/{email key}/{postId}                each user's posts
comments/{postId}/{commentId}                   userEmail, name, text, timestamp
Mentors/{email key}/{mentor name}/{mentor key}  Name, Email
Chats/{email key}/{other key}/{messageId}       senderEmail, messageContent, timestamp, createdAt
```

An "email key" is the email address with every `.` replaced by `,`.
