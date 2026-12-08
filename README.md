# 数学アラーム

時間になると鳴り続け、中学数学の問題を連続で解くと止まるタイマー(Android)。

## APK の作り方(GitHub)
1. GitHub で新しいリポジトリを作り、このフォルダの中身(`.github` を含む)をすべてアップロードする
2. 「Actions」タブ → 「Build APK」が自動で走る(動かないときは「Run workflow」)
3. 完了したら実行結果の「Artifacts」から `math-alarm-apk` をダウンロード → 解凍して `app-debug.apk` を端末にインストール

## 初回の設定
- 通知の許可、Android 14 以降は「全画面通知」の許可
- 練習ボタンで、音なしで問題画面を試せる
