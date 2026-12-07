# Báo cáo: APK từ điển Cambridge — nó làm thế nào, và menu SeeLess nên hiện từ điển ra sao

- File APK phân tích: `dict-app.apk` (6.353.343 byte), tải từ Google Drive ngày 2026-12-03
- Công cụ: `androguard` 4.1.4 + `unzip` + `strings` + `openssl` (không dùng Java/apktool/jadx — máy phân tích không có Java)
- Ngày báo cáo: 2026-12-03
- Bổ sung 2026-12-08: 2 file Manh gửi qua Drive ("Cambridge Dictionary Lookup", "All-in-One Cambridge Dictionary") — kiểm chứng là **Chrome extension (.crx v3), không phải APK**. Phân tích 2 extension + kế hoạch nhúng từ điển trong panel TransPeek đã dời sang doc riêng ở repo mac: `TranManhTuanLabs/TransPeek`, `docs/RESEARCH/dictionary-in-panel/report.md` (xem §D). §A–§C giữ nguyên.
- Kết luận gói gọn: **app này chỉ là một cái WebView bọc trang web Cambridge + vài trò học từ, KHÔNG có dữ liệu từ điển offline, KHÔNG có API, và chỉ nhận text từ app khác qua nút Share (ACTION_SEND) — không hiện được trong menu chọn text của Android.** Muốn menu SeeLess có từ điển thì đừng bắt chước nó; mở tab trình duyệt là rẻ và bền nhất.

---

## A. APK này là gì, làm thế nào

### A.1. Nhận dạng (nguồn: `AndroidManifest.xml`)

| Mục | Giá trị |
|---|---|
| Tên app | **Connect Cambridge Dictionaries** |
| Package | `com.deneme.myswipe` (`deneme` trong tiếng Thổ có nghĩa là "thử/nghiệm" — tên package kiểu app thử) |
| Version | 10.0 (versionCode 10) |
| Ngày build | 31/10/2016 (ngày file trong APK) |
| minSdk / targetSdk | 14 / **23 (Android 6.0)** — app từ 2016, target rất cũ |
| Activity chính | `SplashActivity` → `MainActivity` |
| Chữ ký | Tự ký, CN=`cemil sanli`, hiệu lực 27/03/2016 → 21/03/2041, ký kiểu v1 (JAR) |
| Kích thước | 1 file `classes.dex` 7,3 MB; 91 class của app + 7.745 class tổng (chủ yếu là thư viện Google Play Services); 818 file `res`; không có thư viện native |
| Quyền | Chỉ 5 quyền: `INTERNET`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED`, `WAKE_LOCK`, `com.google.android.c2dm.permission.RECEIVE` (GCM push thời 2016) |

### A.2. Cơ chế tra cứu: WebView bọc web Cambridge + chích JavaScript để "cạo" nghĩa

App **không gọi API từ điển nào và không có dữ liệu từ điển offline**. Toàn bộ việc tra từ làm như sau (nguồn: chuỗi trong `classes.dex`, class `MainActivity$Const`, `MainActivity$Funct`, `MainActivity$ContentFragment`):

1. **Mở trang Cambridge trong WebView.** URL gốc duy nhất trong code là `http://dictionary.cambridge.org` (chú ý: **HTTP, không phải HTTPS**). Có 7 layout chứa WebView: `activity_bbc`, `activity_help`, `activity_word_desc`, `fragment_content`, `fragment_news`, `fragment_online`, `fragment_today`.
2. **Tra từ bằng cách điền form tìm kiếm của chính trang web.** App chích đoạn JavaScript vào trang đã tải:
   `document.getElementsByName('q')[0].value="<từ>"; document.forms['cdo-search-form'].submit();`
   tức là nó không tự ghép URL kiểu `/dictionary/english/<từ>`, mà mở trang chủ Cambridge rồi nhờ form tìm kiếm của trang đó tự chạy.
3. **"Cạo" nghĩa ra khỏi trang web rồi hiện lại.** Sau khi trang kết quả tải xong, app chích tiếp JavaScript: ẩn quảng cáo của trang (`ad_topslot_a`, `mpuslot-container`), lấy phần tử có class `hw` (từ chính) và khối `cdo-tpl__z cdo-tpl-main__z2 clrd` (phần nghĩa), rồi đưa HTML đó qua cầu `JavascriptInterface` tên `HTMLOUT.showHTML(...)` để hiện trong WebView của app (`webViewLoad` nạp lại bằng `loadData` dạng `text/html; charset=UTF-8`). Hàm `parseFile` cũng trích trực tiếp `<span class="def">` / `<span class="def-body">` từ file HTML đã lưu.
4. **Phát âm cũng "mượn" của trang web.** JavaScript gắn sự kiện click vào nút phát âm của trang (`audio_play_button` UK/US), lấy link `data-src-mp3` / `data-src-ogg` rồi phát bằng `new Audio(...)`. Đồng thời ẩn nút share, nút dịch miễn phí và nút lưu từ của trang.
5. **Trang khởi đầu là một bản sao trang Cambridge lưu sẵn trong app.** Asset chỉ có 2 file HTML, nhân đôi ở 2 thư mục: `assets/htmlstart` = `assets/HtmlFile/htmlstart` (114.214 byte — bản sao trang Cambridge, tiêu đề "İngilizce Türkçe Sözlükten Çeviri - Cambridge Dictionary Online", tức **từ điển Anh–Thổ**), và `assets/htmlhelp` = `assets/HtmlFile/htmlhelp` (4.387 byte — trang trợ giúp của app). Không có file dữ liệu từ nào khác.

**Điểm yếu chết người của cách này:** nó bám vào cấu trúc HTML/CSS của trang Cambridge năm 2016 (tên class `cdo-tpl__z`, `hw`, `cdo-search-form`…). Cambridge đã đổi giao diện web nhiều lần từ đó tới nay, nên đoạn "cạo" này rất có thể đã hỏng — **chưa xác minh bằng cách chạy thử APK**, nhưng rủi ro là rõ ràng. Đây cũng là cách làm nằm ngoài điều khoản sử dụng của trang web (app ẩn quảng cáo của Cambridge rồi hiện quảng cáo của mình — xem A.6).

### A.3. Đường nhận text từ app khác: chỉ có Share, KHÔNG có menu chọn text

(nguồn: intent-filter trong `AndroidManifest.xml`, class `MainActivity::handleSendText`)

- **Có: `ACTION_SEND` + `text/plain` → `MainActivity`.** Người dùng chọn text ở app khác → bấm **Share** → chọn "Connect Cambridge Dictionaries" → app mở lên, `handleSendText` đọc `EXTRA_TEXT` rồi tra từ đó. Đây là đường duy nhất app này nhận text từ bên ngoài.
- **KHÔNG có `ACTION_PROCESS_TEXT`.** Nghĩa là app này **không bao giờ hiện trong menu chọn text của Android** (cái menu hiện ra khi bôi đen chữ). Muốn hiện ở đó thì app phải khai báo `PROCESS_TEXT` — app này không khai báo.
- **KHÔNG có `ACTION_VIEW` / `BROWSABLE`.** App không mở được link từ điển (vd bấm link `dictionary.cambridge.org/...` ở trình duyệt sẽ không mở app này).
- **Hệ quả cho SeeLess:** nếu bấm Translate kiểu `PROCESS_TEXT` như SeeLess đang làm với Google Dịch thì **không tới được app này**; chỉ có đường Share (`ACTION_SEND`) mới tới được nó.

### A.4. Tính năng phụ (không phải từ điển thuần)

- **5 tab:** TODAY, ONLINE, NEWS, PAST, DAILY (`SectionsPagerAdapter.getPageTitle`).
- **Từ mỗi ngày + nhắc học:** `AlarmReciever` / `BootReciever` (đặt báo thức sau khi khởi động máy — chú ý tên class viết sai chính tả "Reciever" trong code gốc), `NotificationHelper` gửi thông báo "My words!" / "Connect Cambridge Dictionaries"; văn bản trong app: "Notification is added to remember saved word between times that you define via periodic time…".
- **Từ đã tra/lưu:** lưu vào SQLite `OfflineDictionary.db`, bảng `Word (id, word, date, count)` — chỉ lưu **từ người dùng đã tra**, không chứa nội dung từ điển. Có hàm lấy ngẫu nhiên từ theo ngày (`getDayWords … order by RANDOM()`), đếm số lần học (`count`).
- **Trò chơi học từ:** `HangmanActivity` (treo cổ), `FindWordActivity` (tìm từ) — dùng kho từ đã lưu ("All words is finished", "You don't have word").
- **Tab BBC:** `BBCActivity` mở `http://www.newsinlevels.com` (News in Levels — tin tức tiếng Anh chia cấp độ) trong WebView, cũng có `MyJavaScriptInterface` riêng.

### A.5. Có dữ liệu offline không? — Không

Tên file DB là `OfflineDictionary.db` dễ gây hiểu lầm, nhưng bằng chứng: trong APK **không có file dữ liệu từ điển nào** (assets chỉ có 2 file HTML kể trên); bảng duy nhất trong DB là `Word` — từ người dùng đã tra/lưu. Class `DBReaderDictionary` có tên gợi ý "đọc từ điển từ DB" nhưng không trích được chuỗi hay dữ liệu nào đi kèm — **chưa xác minh nó đọc cái gì**, và vì không có file dữ liệu trong APK nên nó không thể tra nghĩa offline được. Không mạng là app này không tra được từ mới.

### A.6. Quảng cáo / theo dõi (nhận xét ngắn)

- **AdMob:** 1 mã quảng cáo `ca-app-pub-8547835304582038/4624816705` (banner + quảng cáo toàn màn hình `requestNewInterstitial`); activity `AdActivity`, `InAppPurchaseActivity` của Play Services có trong manifest.
- **Theo dõi:** Firebase App Measurement (`AppMeasurementService` / `AppMeasurementReceiver` / `AppMeasurementContentProvider`, `app-measurement.com`) + Google Analytics (`google-analytics.com`, `ssl.google-analytics.com`). **Mã theo dõi cụ thể (UA-…) không trích được từ dex — chưa xác minh.**
- **Lưu ý:** app vừa ẩn quảng cáo của trang Cambridge (JS trong A.2) vừa hiện quảng cáo AdMob của mình. Đây là điểm trừ về điều khoản sử dụng, và là lý do không nên copy nguyên cách làm này.

### A.7. Chỉ có Cambridge — không có Oxford hay hãng nào khác

Tìm trong toàn bộ `classes.dex`: `oxford` = **0 lần**, `collins` / `longman` / `macmillan` / `merriam` / `wordreference` / `linguee` = **0 lần**. App này chỉ biết Cambridge. Ngoài ra app hướng tới người Thổ học tiếng Anh (tiêu đề asset bằng tiếng Thổ, tác giả tên Thổ), không phải app từ điển đa hãng.

### A.8. Rủi ro nếu dùng lại APK này

- App build năm 2016, targetSdk 23: trên Android mới (máy anh là Android 17) có thể chạy nhưng nhiều hành vi cũ đã đổi; **chưa xác minh bằng cách cài + chạy thử.**
- Tra từ qua HTTP (không mã hoá) + cạo HTML theo class CSS năm 2016 → dễ hỏng, không bền.
- Không hiện trong menu chọn text (thiếu `PROCESS_TEXT`) — đúng cái SeeLess đang cần thì nó lại không có.

---

## B. So sánh 4 phương án hiển thị từ điển trong menu SeeLess

Bối cảnh SeeLess hiện tại (để đối chiếu): menu chọn text đã có Translate (`ACTION_PROCESS_TEXT` tới Google Dịch — đã kiểm chứng activity thật trên máy anh) + Copy + nút ⋮ (Share / Tìm trên web); panel Lite là cửa sổ nổi `TYPE_APPLICATION_OVERLAY`; app đã có sẵn đường nhận text từ app khác (`TextCaptureEntryActivity` nhận `PROCESS_TEXT`).

| # | Phương án | Cách làm | Ưu điểm | Nhược điểm | Khả thi trên Android? | Tốn công |
|---|---|---|---|---|---|---|
| 1 | **Mở sang app từ điển khác** | Menu SeeLess bắn intent tới app từ điển đã cài trên máy: `ACTION_SEND` (`EXTRA_TEXT`, `text/plain`) hoặc `ACTION_PROCESS_TEXT` (`EXTRA_PROCESS_TEXT`) | Không viết code tra cứu; dữ liệu chuẩn của hãng; app đích có thể tra offline; dùng được ngay với APK Cambridge này qua `ACTION_SEND` | Phụ thuộc app đích: đã cài chưa + manifest của nó khai báo gì (APK Cambridge này **không** khai báo `PROCESS_TEXT` nên không bao giờ hiện ở menu chọn text; app Cambridge chính chủ / Oxford có khai báo không — **chưa xác minh**); mỗi hãng một kiểu intent; nhảy sang app khác làm mất ngữ cảnh đang đọc; không kiểm soát giao diện; máy không có app đích thì phải có fallback | **Có** — với `ACTION_SEND` làm được ngay hôm nay; với `PROCESS_TEXT` thì tùy app đích | **Thấp** (1 intent + tìm app lúc chạy + fallback) |
| 2 | **Viết riêng 1 APK từ điển** (có đường nhận text) | Xây app từ điển của mình (WebView cạo web như APK này, hoặc gọi API JSON) + khai báo `PROCESS_TEXT` / `ACTION_SEND` để nhận text từ mọi app | Kiểm soát toàn bộ giao diện; hiện thẳng trong menu chọn text của mọi app; thương hiệu riêng | **Tốn công nhất:** 1 app mới hoàn toàn (tra cứu + giao diện + phát âm + lưu từ + duy trì khi web đổi giao diện); dữ liệu khó: API chính chủ của Cambridge **không miễn phí** (theo tra cứu web: trial 30 ngày; trước đây miễn phí dưới 3.000 calls/tháng, trả phí từ £50/tháng — giá hiện tại **chưa xác minh**; API Oxford có tài khoản miễn phí theo bảng khảo sát — chi tiết **chưa xác minh**); API miễn phí `dictionaryapi.dev` (đã kiểm chứng tồn tại: `GET https://api.dictionaryapi.dev/api/v2/entries/en/<từ>`, không cần key, JSON) thì **chỉ có tiếng Anh, nguồn Wiktionary, giới hạn ~450 lượt/5 phút/IP**, không phải dữ liệu Cambridge/Oxford; cạo web thì mong manh + rủi ro điều khoản như APK này; thêm 1 APK để build/ký/phát hành/bảo trì | Có, nhưng là **1 dự án riêng**, không phải 1 tính năng | **Cao nhất** |
| 3 | **Tự vẽ khung WebView trong SeeLess** | Thêm màn tra từ điển bằng WebView, nạp trang Cambridge/Oxford với từ đã chọn | Ở trong SeeLess, không nhảy app; dùng được mọi trang từ điển; không cần app đích, không cần API | WebView nặng (tốn RAM, mở chậm); cần mạng; **chỉ nên đặt ở Full (màn trong app chính), KHÔNG đặt ở Lite overlay** — panel nổi là chỗ xem nhanh: bàn phím/focus trong cửa sổ nổi rất khó chịu, đọc dài không hợp, overlay không phải chỗ tra cứu; nếu cạo/ẩn phần trang như APK này thì mong manh theo giao diện web + rủi ro điều khoản; phải tự xử lý link nội bộ, nút phát âm, trạng thái tải | Có — ở Full; ở Lite thì chạy được về kỹ thuật nhưng **không nên** | **Trung bình** (1 màn WebView + xử lý link/tải; đắt hơn mở trình duyệt, rẻ hơn viết APK riêng) |
| 4 | **Mở tab trình duyệt mới** | Menu bắn `ACTION_VIEW` tới URL tra từ của từng hãng, hoặc Chrome Custom Tab (mở trong khung của app, có nút quay lại, không văng hẳn sang trình duyệt) | **Đơn giản nhất** (~chục dòng, 1 intent); không bảo trì dữ liệu, luôn là dữ liệu mới nhất của hãng; thêm hãng mới chỉ thêm 1 URL; không rủi ro điều khoản (mở trang chính chủ bình thường); không cần app đích, không cần API | Rời SeeLess sang trình duyệt (Custom Tab đỡ hơn: vẫn ở trong "khung" app, vuốt là về); cần mạng; URL từng hãng phải đúng mẫu | **Có — ngay hôm nay** | **Thấp nhất** |

**URL tra từ đã kiểm chứng qua kết quả tìm kiếm (không bịa):**

| Hãng | Mẫu URL (thay `<từ>` bằng từ đã chọn, mã hoá URL) | Nguồn kiểm chứng |
|---|---|---|
| Cambridge (Anh–Anh) | `https://dictionary.cambridge.org/dictionary/english/<từ>` | Kết quả tìm kiếm trả về đúng URL này cho từ "hello" / "say hello" |
| Cambridge (Learner) | `https://dictionary.cambridge.org/dictionary/learner-english/<từ>` | Kết quả tìm kiếm trả về đúng URL này |
| Oxford Learner's (Anh–Anh) | `https://www.oxfordlearnersdictionaries.com/definition/english/<từ>` | Kết quả tìm kiếm trả về đúng URL này cho từ "hello" |
| Oxford Learner's (Anh–Mỹ) | `https://www.oxfordlearnersdictionaries.com/definition/american_english/<từ>` | Kết quả tìm kiếm trả về đúng URL này |

Lưu ý: các mẫu trên là URL của **trang web** từng hãng — dùng cho phương án 4 (và phương án 3). URL của **API** chính chủ Cambridge/Oxford là chuyện khác (xem phương án 2) và không dùng ở đây.

**Về câu hỏi "menu có nên hiện các loại từ điển không":** Nên — nhưng đặt ở **menu ⋮ của Full** (chỗ đã có Share / Tìm trên web), dạng mục "Từ điển ▸" mở ra danh sách Cambridge / Oxford / … rồi bấm hãng nào thì mở hãng đó. **Lite giữ nguyên 2 icon Translate + Copy**, đừng nhồi thêm — panel nổi là chỗ bấm nhanh, không phải chỗ chọn lựa.

---

## C. Khuyến nghị

### Phương án chính: Phương án 4 — mở tab trình duyệt (ưu tiên Chrome Custom Tab)

**Vì sao chọn nó:**
- Rẻ nhất, bền nhất: không viết code tra cứu, không bảo trì dữ liệu, không sợ web đổi giao diện (vì mở nguyên trang của hãng), không rủi ro điều khoản.
- Đúng thứ anh hỏi: menu hiện được **nhiều hãng** (Cambridge, Oxford, thêm hãng khác chỉ thêm 1 URL vào danh sách).
- Hợp với cách SeeLess đang làm: nút Translate đã mở panel nổi bằng intent, nút Tìm web đã mở trình duyệt — thêm "Từ điển" là cùng một kiểu việc, không phát sinh kiến trúc mới.

**Thứ tự làm (đề xuất):**

1. **Bước 1 — làm ngay trong đợt tới (phương án 4):** trong menu ⋮ của **Full** thêm mục "Từ điển ▸" → danh sách Cambridge / Oxford Learner's (Anh–Anh) / Oxford Learner's (Anh–Mỹ) → bấm hãng nào thì mở URL tra từ đó bằng **Chrome Custom Tab** (ở trong ngữ cảnh app, có nút quay lại); nếu máy không có trình duyệt hỗ trợ Custom Tab thì fallback `ACTION_VIEW` mở trình duyệt thường. Từ điển lấy từ từ đã chọn (1 từ; nếu chọn cả cụm thì chỉ lấy từ đầu tiên hoặc mở trang tìm kiếm của hãng — cần chốt lúc làm).
2. **Bước 2 — sau bước 1 (phương án 1):** thêm "Mở bằng app từ điển" — lúc chạy tìm app đã cài nhận `ACTION_SEND` với `text/plain` (APK Cambridge này nhận ngay) hoặc `PROCESS_TEXT` (kiểm tra lúc chạy như đã làm với Google Dịch, lọc đúng package). Chỉ hiện mục này khi máy có app nhận; không có thì ẩn đi, khỏi làm phiền.
3. **Bước 3 — chỉ làm khi anh muốn tra từ mà không rời app (phương án 3):** khung WebView đặt ở **Full** (màn riêng trong app chính, mở từ menu ⋮), **không đặt ở Lite overlay**. Nạp thẳng URL hãng (không cạo/ẩn phần trang như APK này — vừa bền vừa đúng điều khoản).
4. **Không làm (phương án 2):** đừng viết riêng 1 APK từ điển — trừ khi anh quyết làm sản phẩm từ điển riêng. Tốn công nhất mà giá trị thêm so với bước 1+2 là thấp: API Cambridge trả phí, API miễn phí thì không phải dữ liệu Cambridge/Oxford, cạo web thì mong manh như APK này đã chứng minh.

**Tóm lại 1 câu:** menu Từ điển nằm ở ⋮ của Full, bấm hãng nào mở tab trình duyệt (Custom Tab) của hãng đó — xong bước 1 là dùng được ngay, các bước sau chỉ làm khi anh thấy thiếu.

---

## D. Phân tích 2 extension + kế hoạch nhúng từ điển trong panel TransPeek — xem doc repo mac

2 file Manh gửi 08/12/2026 ("Cambridge Dictionary Lookup", "All-in-One Cambridge Dictionary") kiểm chứng là **Chrome extension (.crx v3), không phải APK** — không file nào là APK `com.deneme.myswipe` v10.0 ở §A. Phân tích chi tiết 2 extension (cách mở popup, chiều cao popup, những gì TransPeek học được) + kế hoạch nhúng từ điển trong panel TransPeek (WebView làm mặc định; mở tạm ở vị trí right panel, nút Back góc trên trái về center; nút chọn cách mở link ở tab Dictionary trong Settings) đã dời sang doc riêng ở repo mac:

- **Repo:** `TranManhTuanLabs/TransPeek` — `docs/RESEARCH/dictionary-in-panel/report.md` (tiếng Anh)

Doc này (repo SeeLess) chỉ giữ lại phần phân tích APK (§A–§C) và bằng chứng của nó ở Phụ lục.

---

## Phụ lục: bằng chứng đã trích (để đối chiếu lại)

| Khẳng định | Nguồn trong APK |
|---|---|
| Tên, package, version, SDK | `AndroidManifest.xml`: `Connect Cambridge Dictionaries`, `com.deneme.myswipe`, 10.0 (code 10), minSdk 14, targetSdk 23 |
| Chữ ký tự ký CN=cemil sanli | `META-INF/CERT.RSA` (openssl pkcs7), 27/03/2016 → 21/03/2041 |
| Chỉ nhận `ACTION_SEND`, không `PROCESS_TEXT`/`VIEW` | Intent-filter `MainActivity` (`MAIN` + `SEND`, `text/plain`); `SplashActivity` chỉ `MAIN` + `LAUNCHER` |
| `handleSendText` đọc `EXTRA_TEXT` | `classes.dex`: `MainActivity::handleSendText` |
| WebView bọc `http://dictionary.cambridge.org` | `classes.dex`: `MainActivity$Const` (URL gốc duy nhất); 7 layout có WebView |
| Tra từ bằng JS điền form `q` + submit | `classes.dex`: `MainActivity$Const` — `document.getElementsByName('q')[0].value="%s"; document.forms['cdo-search-form'].submit();` |
| Cạo nghĩa qua `HTMLOUT.showHTML` + class `hw` / `cdo-tpl__z cdo-tpl-main__z2 clrd`; ẩn quảng cáo trang; phát âm qua `data-src-mp3`/`ogg` | `classes.dex`: `MainActivity$Const` (2 đoạn JavaScript chích vào trang) |
| Asset là bản sao trang Cambridge (Anh–Thổ), không có dữ liệu từ | `assets/htmlstart` (114.214 byte, tiêu đề "İngilizce Türkçe Sözlükten Çeviri - Cambridge Dictionary Online"), `assets/htmlhelp` (4.387 byte); không có file .db/.json từ điển nào trong assets |
| DB chỉ lưu từ người dùng | `classes.dex`: `DBHelper` — `OfflineDictionary.db`, `CREATE TABLE Word (id INTEGER PRIMARY KEY,word TEXT,date DATE,count INTEGER)` |
| 5 tab TODAY/ONLINE/NEWS/PAST/DAILY | `classes.dex`: `MainActivity$SectionsPagerAdapter::getPageTitle` |
| Nhắc từ mỗi ngày, game treo cổ/tìm từ, tab BBC → newsinlevels.com | `AlarmReciever`, `BootReciever`, `NotificationHelper`, `HangmanActivity`, `FindWordActivity`, `BBCActivity` + URL `http://www.newsinlevels.com` |
| AdMob 1 mã; Firebase App Measurement; Google Analytics | `classes.dex`: `ca-app-pub-8547835304582038/4624816705`; `AppMeasurementService/Receiver/Provider`; `google-analytics.com` |
| Không có Oxford/Collins/Longman/Macmillan/Merriam | `strings classes.dex` grep = 0 lần cho tất cả các tên đó |
### Chưa xác minh (ghi rõ để khỏi nhầm là kết luận)

- APK có chạy được và tra từ được trên Android 17 không (chỉ phân tích tĩnh, không cài/chạy thử).
- `DBReaderDictionary` đọc cái gì (không trích được chuỗi đi kèm; nhưng vì không có file dữ liệu trong APK nên không thể tra nghĩa offline).
- Mã theo dõi cụ thể (UA-…) — không trích được từ dex.
- App Cambridge chính chủ và app Oxford có khai báo `PROCESS_TEXT` không (cần kiểm tra manifest của từng app đó trên máy, như đã làm với Google Dịch).
- Giá hiện tại của API Cambridge chính chủ; chi tiết tài khoản miễn phí của API Oxford (chỉ có bảng khảo sát cũ nói "có").
- App này còn trên Play Store không.
