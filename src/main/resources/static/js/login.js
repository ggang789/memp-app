const otpInput = document.getElementById('otpInput');
const errorMsg = document.getElementById('errorMsg');
const btnLogin = document.getElementById('btnLogin');

otpInput.addEventListener('keydown', e => {
  if (e.key === 'Enter') doLogin();
});

otpInput.addEventListener('input', () => {
  errorMsg.textContent = '';
  if (otpInput.value.length > 6) otpInput.value = otpInput.value.slice(0, 6);
});

async function doLogin() {
  const code = otpInput.value.trim();
  if (code.length !== 6) { errorMsg.textContent = '6자리 코드를 입력하세요.'; return; }

  btnLogin.disabled = true;
  errorMsg.textContent = '';

  try {
    const res = await fetch('/api/totp/verify', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ code }),
    });

    if (res.ok) {
      window.location.replace('/');
    } else {
      errorMsg.textContent = '코드가 올바르지 않습니다. 다시 시도하세요.';
      otpInput.value = '';
      otpInput.focus();
    }
  } catch {
    errorMsg.textContent = '서버 연결에 실패했습니다.';
  } finally {
    btnLogin.disabled = false;
  }
}

let qrLoaded = false;
async function toggleQr() {
  const section = document.getElementById('qrSection');
  const isVisible = section.classList.contains('visible');
  if (isVisible) { section.classList.remove('visible'); return; }

  section.classList.add('visible');
  if (qrLoaded) return;

  try {
    const res = await fetch('/api/totp/setup');
    const data = await res.json();
    document.getElementById('qrImage').src = data.qrDataUri;
    document.getElementById('secretBox').textContent = data.secret;
    qrLoaded = true;
  } catch {
    document.getElementById('secretBox').textContent = '로드 실패. 새로고침 후 다시 시도하세요.';
  }
}

otpInput.focus();
