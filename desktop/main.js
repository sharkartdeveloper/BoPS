const { app, BrowserWindow, shell, dialog, Notification } = require('electron');
const HOME = 'https://bopssharkart.blogspot.com/';
const RELEASES = 'https://github.com/sharkartdeveloper/BoPS/releases';
const inside = u => { try { return new URL(u).hostname.startsWith('bopssharkart.blogspot.'); } catch { return false; } };

const ASK = `new Promise(done => {
  if (document.getElementById('bops-exit')) return done(false);
  const d = document.createElement('div'); d.id = 'bops-exit';
  d.style.cssText = 'position:fixed;inset:0;z-index:2147483647;background:#000b;display:flex;align-items:center;justify-content:center;font-family:sans-serif';
  const b = 'flex:1;padding:12px;border:0;border-radius:16px;color:#fff;font-weight:bold;cursor:pointer;';
  d.innerHTML = '<div style="width:340px;padding:24px;border:2px solid #2e5090;border-radius:24px;background:#12173a;color:#fff;text-align:center">'
    + '<h3 style="margin:0">KELUAR GAME?</h3><p style="color:#a9b4cc">Yakin ingin meninggalkan pertempuran?</p>'
    + '<div style="display:flex;gap:12px"><button style="' + b + 'background:#3d4c63">BATAL</button>'
    + '<button style="' + b + 'background:#f59e0b">KELUAR</button></div></div>';
  document.body.appendChild(d);
  d.querySelectorAll('button').forEach((x, i) => x.onclick = () => { d.remove(); done(i === 1); });
})`;

app.whenReady().then(async () => {
  app.setAppUserModelId('gevo.bops.sharkart');
  const win = new BrowserWindow({ width: 1280, height: 720, fullscreen: true, backgroundColor: '#000000', autoHideMenuBar: true });
  win.removeMenu();
  const web = win.webContents;
  let quitting = false;
  const ask = async () => {
    let yes;
    try { yes = await web.executeJavaScript(ASK); } catch { yes = true; }
    if (yes) { quitting = true; win.destroy(); }
  };
  win.on('close', e => { if (!quitting) { e.preventDefault(); ask(); } });
  web.on('before-input-event', (e, i) => {
    if (i.type !== 'keyDown') return;
    if (i.key === 'Escape') ask();
    if (i.key === 'F11') win.setFullScreen(!win.isFullScreen());
  });
  web.setWindowOpenHandler(({ url }) => { if (url.startsWith('https:')) shell.openExternal(url); return { action: 'deny' }; });
  web.on('will-navigate', (e, url) => {
    if (!inside(url)) { e.preventDefault(); if (url.startsWith('https:')) shell.openExternal(url); }
  });
  await win.loadFile('splash.html');
  await new Promise(r => setTimeout(r, 5000));
  try { await win.loadURL(HOME); }
  catch { dialog.showMessageBox(win, { message: 'Tidak ada koneksi. Periksa internet lalu buka lagi.' }); }
  try {
    const tag = (await (await fetch('https://api.github.com/repos/sharkartdeveloper/BoPS/releases/latest')).json()).tag_name.replace(/^v/i, '');
    if (tag.localeCompare(app.getVersion(), undefined, { numeric: true }) > 0) {
      const text = 'Versi ' + tag + ' sudah tersedia.';
      new Notification({ title: 'Update tersedia', body: text }).show();
      const r = await dialog.showMessageBox(win, { message: text, buttons: ['Download', 'Nanti'], cancelId: 1 });
      if (r.response === 0) shell.openExternal(RELEASES);
    }
  } catch {}
});
app.on('window-all-closed', () => app.quit());
