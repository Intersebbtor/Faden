<div align="center">

<img src="docs/images/icon.png" width="112" alt="Faden icon">

# Faden

**The Reddit client for people who miss Sync.**

Free. No ads, no tracking, no account with us.

[![Get it on Obtainium](https://img.shields.io/badge/Obtainium-Get%20it-7C4DFF?style=for-the-badge)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Radixtrator/Faden)
[![Latest release](https://img.shields.io/github/v/release/Radixtrator/Faden?style=for-the-badge&label=APK)](https://github.com/Radixtrator/Faden/releases/latest)
[![Support on Ko-fi](https://img.shields.io/badge/Ko--fi-Support-FF5E5B?style=for-the-badge&logo=kofi&logoColor=white)](https://ko-fi.com/radixtrator)

[![Platform](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Licence](https://img.shields.io/badge/licence-MIT-blue)](LICENSE)

<img src="docs/images/hero.jpg" alt="Faden screens: a feed in the small cards layout, the same feed as large cards, a threaded comment page, and the Explore sheet" width="100%">

</div>

## Features

- **Sync's feel, rebuilt from scratch**: bottom navigation, the Explore sheet, the big feed header and the ⋯ button, where you expect them
- **Six feed layouts**, from a dense list to full-width cards and slides, chosen per feed
- **Threaded comments that are easy to follow**: coloured rails, tap to fold a reply chain, long-press for quick actions
- **Swipe actions on posts and comments**: drag further for a second or third action, all configurable
- **Images, galleries, GIFs and videos open in the app**, with zoom and swipe-to-close
- **Several accounts** with a quick switcher, or browse logged out
- **Write without leaving the app**: replies, edits, private messages and new posts, with a markdown toolbar
- **Private by design**: no server, no analytics and no ads. [PRIVACY.md](PRIVACY.md) lists every site it talks to

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/images/screenshot-feed.jpg" width="200" alt="Frontpage feed in the cards layout"><br><sub>Cards layout</sub></td>
    <td align="center"><img src="docs/images/screenshot-layouts.jpg" width="200" alt="Frontpage feed in the small cards layout"><br><sub>Small cards layout</sub></td>
    <td align="center"><img src="docs/images/screenshot-comments.jpg" width="200" alt="A comment thread with coloured reply rails"><br><sub>Threaded comments</sub></td>
    <td align="center"><img src="docs/images/screenshot-viewer.jpg" width="200" alt="A photo open in the image viewer"><br><sub>Image viewer</sub></td>
  </tr>
</table>

<details>
<summary><b>Full feature list</b></summary>

**Browsing**
- Front page, Popular, All, subreddits and custom feeds, with every sort (Top and Controversial from the past hour to all time)
- Six feed layouts (List, Compact, Smaller cards, Small cards, Cards, Slides), chosen per feed. Cards tile into two columns on wide screens, and posts you've read are dimmed
- Explore sheet with favourites, subscriptions and moderated communities with their icons, most visited with counts, recent searches and visits, a default feed to open at launch, and a ⋮ menu on every row
- Bottom navigation, account switcher under the avatar, a More actions grid (toolbar ⋮ or the ⋯ button), and toolbars that hide while you scroll
- Search for posts and communities, optionally inside one subreddit
- Community info with join/leave and the sidebar; user profiles with karma and overview, posts, comments, saved and upvoted tabs

**Comments**
- A rail for every level of the thread; tap to fold replies (with a "+N" count)
- Long-press a comment for an inline action bar: vote, save, profile, reply, go to parent, more options
- Comment sort, search inside a thread, collapse all, "load more" and "continue this thread" without leaving the app
- Links in posts and comments get footnote numbers and a preview card each
- Reopening a post returns to where you left off, with the same threads folded

**Actions**
- Extended swipe on posts and comments: drag left, further for the next of three actions (defaults: upvote, downvote, hide on posts; upvote, save, reply on comments)
- Vote, save, hide, delete and share
- Reddit links (posts, comments, subreddits, users, i.redd.it, v.redd.it, .gifv) open in the app; everything else opens in Custom Tabs

**Media**
- Zoomable image and gallery viewer, animated GIFs, v.redd.it and mp4 video; swipe up or down to close

**Writing and accounts**
- Replies, edits, private messages, and text and link posts, with a markdown toolbar
- Photo and gallery posts (up to 20 pictures with captions), video posts (up to 15 minutes, with upload progress),
  and pictures inside posts and comments; share a link, picture or video to Faden to start a post
- Inbox with an unread badge
- Multiple accounts with a switcher, plus logged-out browsing

**Notifications**
- New messages and replies, with Reply and Mark read right in the notification
- New posts in communities you watch, and reminders to come back to a post

**Moderation**
- Modqueue, reports, spam, edited, unmoderated and new comments for communities you moderate, with approve, remove
  and spam
- A Moderate menu on posts and comments in those communities: approve, remove or spam, lock, sticky (posts in
  slot 1 or 2, your own top comment), distinguish, mark NSFW or spoiler, ignore reports, and ban (length, reason,
  message) or mute the author
- Modmail: read, reply and archive

**Settings**
- System, light, dark and black (AMOLED) themes, Material You colours
- Hide, blur or show NSFW posts; blur spoilers
- Default comment sort, muted videos, slide to go back, in-app browser

**Not yet:** widgets.

</details>

## Install

The recommended way to install Faden is with [Obtainium](https://github.com/ImranR98/Obtainium), which installs
the app straight from this repo's GitHub releases and tells you when a new version comes out.

1. Install Obtainium from its [releases page](https://github.com/ImranR98/Obtainium/releases) or from
   [F-Droid](https://f-droid.org/packages/dev.imranr.obtainium.fdroid/).
2. Add Faden, either way works:
   - On your phone, tap **[add Faden to Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/Radixtrator/Faden)**, or
   - in Obtainium, tap **Add app**, paste `https://github.com/Radixtrator/Faden` as the source URL, and tap **Add**.
3. Tap **Install**. Android may ask you to allow Obtainium to install apps; allow it.

Obtainium then checks for updates in the background and offers each new release. Beta versions are published as
pre-releases and are skipped unless you turn on **Include prereleases** in the app's settings in Obtainium.

**Without Obtainium:** download the `faden-v….apk` file from the latest
[release](https://github.com/Radixtrator/Faden/releases/latest) and open it on your phone. You'll need to
repeat this by hand for each update.

### First launch

Reddit no longer hands out new API keys, so on first launch Faden asks for a Reddit client ID.
[Reddit API access](faden/README.md#reddit-api-access) explains what to enter.

## Privacy

Faden has no server, analytics or ads. [PRIVACY.md](PRIVACY.md) lists what it stores and every site it connects to.

## Support

Faden is free. If you'd like to chip in, you can [donate on Ko-fi](https://ko-fi.com/radixtrator); the same link is
in the app under Settings › Everything else › Support Faden.

[![Support on Ko-fi](https://img.shields.io/badge/Ko--fi-Support%20Faden-FF5E5B?style=for-the-badge&logo=kofi&logoColor=white)](https://ko-fi.com/radixtrator)

## Development

The Android project lives in [`faden/`](faden/). Its [README](faden/README.md) covers building, the
project layout, and how releases are published.

## Credits

- Faden is an independent app. It is modelled on how Sync for Reddit behaved, but uses none of its code or assets,
  and isn't affiliated with Sync or Reddit.
- Photos in the screenshots are from [Unsplash](https://unsplash.com), served by [Lorem Picsum](https://picsum.photos):
  [forest](https://unsplash.com/photos/7FLh300YONc) by Orlova Maria,
  [puppy](https://unsplash.com/photos/8wTPqxlnKM4) by André Spieker,
  [valley](https://unsplash.com/photos/c54ZhWDLEDo) by Aleksandra Boguslawska,
  [phone](https://unsplash.com/photos/Zdcq3iKly6g) by Thom, and
  [mountains](https://unsplash.com/photos/6Rf6EjvdiN4) by Casey Fyfe.
  The posts, usernames and comments are made-up sample data.

## Licence

[MIT](LICENSE) © Lucas Plabst
