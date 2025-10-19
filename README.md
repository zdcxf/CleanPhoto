# CleanPhoto

SwipeReviewScreen (Jetpack Compose)

This repository includes a Compose implementation of a vertical swipe review screen with the following features:

- Card stack: current photo full-screen with lightweight previews for previous/next
- Vertical gestures: swipe up to Delete, swipe down to Keep, with snap-back animation
- Visual feedback: red "Delete" label on upward drag, green "Keep" label on downward drag
- Haptic feedback when crossing thresholds
- Accessibility: equivalent Keep/Delete buttons and TalkBack custom actions and descriptions

Path: app/src/main/java/com/cleanphoto/swipereview/SwipeReviewScreen.kt

How to use:

- Call SwipeReviewScreen(items, onKeep, onDelete) from your Compose UI, passing a list of ReviewItem
- Provide callbacks to handle Keep/Delete decisions

Note: This is a UI-only implementation that uses placeholder content for the image area. Integrate your own image loader (e.g., Coil) where indicated in the file.
