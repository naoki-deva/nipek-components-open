# NiPEK Components Open

DeVaOS向けのAndroid Viewコンポーネントです。既存のAndroidプロジェクト内で、
利用側モジュールの `build.gradle.kts` に `implementation(project(":nipek-components-open"))`
を追加してください。対象はAPI 34以降です。同梱の `:app` では、Wheel Pickerで
プレビューの進捗率を変更し、TopBarの「リセット」で初期値に戻せます。

## Progress Indicator

処理の完了率を `0f` から `1f` で渡します。後から同じインスタンスの
`progress` を更新できます。

```kotlin
import com.example.nipek_components_open.NiPEKProgressIndicator

val indicator = NiPEKProgressIndicator(context).apply {
    progress = 0.75f
    contentDescription = "ファイルのアップロード"
}
container.addView(indicator)
```

`indicator.style = NiPEKProgressIndicator.Style(widthDp = 240f, heightDp = 8f, cornerRadiusDp = 4f)`
で表示寸法を指定できます。角丸を省略すると、実際のバーの高さに合わせて両端が丸くなります。
実装の既定値は幅160dp・高さ6dpで、親のレイアウト制約に従います。横幅いっぱいに配置する例はサンプルアプリにあります。
バーの塗りはNiPEK指定の4色で、未完了トラックはライト・ダークに合わせて切り替わります。
正確な完了率を求められない処理には、読み込み中の表示やプレースホルダーを使ってください。
[公式仕様](https://devadesignsystemdocs.devadeepmind.workers.dev/docs/components/display/progress-indicator)

## Wheel Picker

候補を表示順に渡し、必要に応じて初期インデックスと変更リスナーを指定します。

```kotlin
import com.example.nipek_components_open.NiPEKWheelPicker

val picker = NiPEKWheelPicker(context).apply {
    contentDescription = "表示する期間"
    setItems(listOf("1週間", "2週間", "1か月", "2か月", "3か月"), selectedIndex = 2)
    onSelectionChanged = { _, value -> periodLabel.text = value }
}
container.addView(picker)
```

```kotlin
picker.style = NiPEKWheelPicker.Style(
    rowHeightDp = 52f,
    textSizeSp = 30f,
    horizontalPaddingDp = 16f,
    textColor = 0xFF183153.toInt(),
    backgroundColor = 0xFFF0F5FF.toInt(),
    adjacentTextScale = 0.82f,
    outerTextScale = 0.66f,
)
```

幅は親レイアウトの `LayoutParams`、書体は `Style(typeface = ...)` で指定できます。
実装の既定値は行高48dp・文字サイズ28spです。`rowHeightDp` は最小行高で、拡大した文字に合わせて行が広がります。
色を省略した場合、背景は透過し、文字色はライト・ダークに合わせて切り替わります。

- `selectedIndex` と `selectedValue` で現在の値を取得できます。空の場合はそれぞれ `-1` と `null` です。候補の端では範囲内の値だけを表示します。
- リスナーは操作中も中央に最も近い値が切り替わるたびに呼ばれます。`selectedIndex` や `setItems` による更新はリスナーを呼びません。画面を再生成する場合は必要に応じて選択を画面側で保存してください。
- スワイプ、行タップ、上下キー、スクリーンリーダーの前後の値への操作に対応します。`selectionHapticsEnabled = false` で触覚を無効化できます。OSでアニメーションが無効な場合、または `reduceMotion = true` のときは、指を離した後の移動とスワイプ時の縮小を抑えます。

[公式仕様](https://devadesignsystemdocs.devadeepmind.workers.dev/docs/components/selection/wheel-picker)

## TopBar

画面上端に置くタイトルと操作の領域です。幅いっぱいに配置すると、背景のフェードが画面全幅に広がります。

```kotlin
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import com.example.nipek_components_open.NiPEKTopBar

val topBar = NiPEKTopBar(context).apply {
    title = "ライブラリ"
    setEndAction("更新") { refreshLibrary() }
}
container.addView(topBar, MATCH_PARENT, WRAP_CONTENT)
```

- `setStartAction` と `setEndAction` は標準のテキストボタンを配置します。独自の操作要素は `setStartContent(view)`、`setEndContent(view)` で差し替えられます。`null` を渡すと取り除けます。独自ビューの文字やアイコンの色には `topBar.foregroundColor` を使えます。
- ライトでは黒→透明のフェードと白文字、ダークでは白→透明のフェードと黒文字が既定です。画面固有の背景には `Style(backgroundTone = …)`、独自の配色には `gradientColor` と `foregroundColor` を指定できます。
- `Style` で最小行高、行の下に続くフェードの長さ、左右の余白、操作との間隔、タイトルの文字サイズと最大行数を調整できます。既定のタイトルは1行で、狭い画面では末尾を省略します。
- edge-to-edgeの画面でステータスバーの背後から描くときは、`avoidSystemBars = true` を指定します。タイトルと操作だけが上端・左右のセーフエリアを避け、背景は全幅に描かれます。ステータスバーのアイコン色は画面側で設定します。

[公式仕様](https://devadesignsystemdocs.devadeepmind.workers.dev/docs/components/navigation/topbar)
