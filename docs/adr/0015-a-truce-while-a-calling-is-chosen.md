# A Truce while a Calling is chosen

The choice of a Calling opens by itself on arrival on Floor 3, in a place where monsters are, and a Crawler should read three cards in peace. The game cannot be paused for one Crawler, so the world leaves that Crawler alone instead: monsters neither notice nor target them, nothing hurts them, and neither they nor their pets hurt anything. The last part keeps the Truce from being a free minute of fighting.

- The engine alone knows who is choosing and for how long. The adapter asks it (`CallingHooks.isChoosing`) at every hit and every look, so nothing has to be switched off again when the choice ends, the Crawler leaves or the Crawl begins anew.
- The minute counts only while the Crawler is online. Leaving pauses it, and rejoining shows the same three offers with the time that was left, so leaving neither rolls new offers nor loses the choice.
- Closing the screen does not end the Truce or decline the choice. When the minute is over the Host picks the first offer, the one the Footage fits best.
- Kills that Passives cause carry the Crawler as their cause, and blasts from a Passive use the blast damage type, so experience, Audience and Achievements count them like any other kill without knowing about Callings.
