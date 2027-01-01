import UIKit
import WebKit

@main
class AppDelegate: UIResponder, UIApplicationDelegate {
    var window: UIWindow?
    func application(_ app: UIApplication, didFinishLaunchingWithOptions o: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
        window = UIWindow(frame: UIScreen.main.bounds)
        window?.rootViewController = Game()
        window?.makeKeyAndVisible()
        return true
    }
}

class Game: UIViewController, WKNavigationDelegate, WKUIDelegate {
    let web = WKWebView()
    override var prefersStatusBarHidden: Bool { true }
    override var prefersHomeIndicatorAutoHidden: Bool { true }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .black
        web.frame = view.bounds
        web.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        web.scrollView.contentInsetAdjustmentBehavior = .never
        web.navigationDelegate = self
        web.uiDelegate = self
        view.addSubview(web)
        web.load(URLRequest(url: URL(string: "https://bopssharkart.blogspot.com/")!))

        let cover = UIView(frame: view.bounds)
        cover.autoresizingMask = web.autoresizingMask
        cover.backgroundColor = .black
        let logo = UIImageView(image: UIImage(named: "studio.png"))
        logo.contentMode = .scaleAspectFit
        logo.alpha = 0
        logo.translatesAutoresizingMaskIntoConstraints = false
        cover.addSubview(logo)
        view.addSubview(cover)
        NSLayoutConstraint.activate([
            logo.centerXAnchor.constraint(equalTo: cover.centerXAnchor),
            logo.centerYAnchor.constraint(equalTo: cover.centerYAnchor),
            logo.widthAnchor.constraint(equalTo: cover.widthAnchor, multiplier: 0.3),
            logo.heightAnchor.constraint(equalTo: cover.heightAnchor, multiplier: 0.3)
        ])
        UIView.animate(withDuration: 1) { logo.alpha = 1 }
        UIView.animate(withDuration: 1, delay: 4, options: [], animations: { logo.alpha = 0 }) { _ in
            cover.removeFromSuperview()
            self.checkUpdate()
        }
    }

    func checkUpdate() {
        let api = URL(string: "https://api.github.com/repos/sharkartdeveloper/BoPS/releases/latest")!
        URLSession.shared.dataTask(with: api) { data, _, _ in
            guard let data = data,
                  let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any],
                  let tag = json["tag_name"] as? String,
                  let current = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String else { return }
            let latest = tag.replacingOccurrences(of: "v", with: "")
            if latest.compare(current, options: .numeric) == .orderedDescending {
                DispatchQueue.main.async {
                    self.ask("Update tersedia", "Versi \(latest) sudah tersedia.", "Download") {
                        UIApplication.shared.open(URL(string: "https://github.com/sharkartdeveloper/BoPS/releases")!)
                    }
                }
            }
        }.resume()
    }

    func ask(_ title: String, _ text: String, _ yes: String, _ action: @escaping () -> Void) {
        let a = UIAlertController(title: title, message: text, preferredStyle: .alert)
        a.addAction(UIAlertAction(title: "Batal", style: .cancel))
        a.addAction(UIAlertAction(title: yes, style: .default) { _ in action() })
        present(a, animated: true)
    }

    func webViewDidClose(_ w: WKWebView) {
        ask("Keluar Game?", "Yakin ingin keluar?", "Keluar") { exit(0) }
    }

    func webView(_ w: WKWebView, decidePolicyFor n: WKNavigationAction, decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
        if let url = n.request.url, n.targetFrame?.isMainFrame != false,
           url.host?.hasPrefix("bopssharkart.blogspot.") != true, url.scheme == "https" {
            UIApplication.shared.open(url)
            decisionHandler(.cancel)
        } else {
            decisionHandler(.allow)
        }
    }
}
