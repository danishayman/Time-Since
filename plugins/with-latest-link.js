const { withMainActivity } = require('expo/config-plugins');

const ON_NEW_INTENT = `
  // Android can kill the app and keep its task. A tap on a widget then reopens
  // the old activity and hands it the link before React Native is listening, so
  // the link is kept for when JavaScript asks what the app was opened with.
  override fun onNewIntent(intent: Intent) {
    setIntent(intent)
    super.onNewIntent(intent)
  }
`;

/** Opens the timer a widget shows even when Android had killed the app. */
module.exports = function withLatestLink(config) {
  return withMainActivity(config, (mod) => {
    let source = mod.modResults.contents;
    if (source.includes('fun onNewIntent(')) {
      return mod;
    }

    const activity = /class MainActivity : ReactActivity\(\) \{\n/;
    const firstImport = /^import /m;
    if (!activity.test(source) || !firstImport.test(source)) {
      throw new Error('with-latest-link: MainActivity.kt is not laid out as expected.');
    }
    source = source.replace(activity, (match) => match + ON_NEW_INTENT + '\n');
    if (!source.includes('import android.content.Intent\n')) {
      source = source.replace(firstImport, 'import android.content.Intent\nimport ');
    }
    mod.modResults.contents = source;
    return mod;
  });
};
