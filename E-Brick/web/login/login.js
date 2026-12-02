import * as lib from "/lib.js";

lib.aplicarFavicon();

const form = document.getElementById("form-login");
const usuario = document.getElementById("usuario");
const senha = document.getElementById("senha");
const erro = document.getElementById("erro");
const entrar = document.getElementById("entrar");
const mostrar = document.getElementById("mostrar-senha");

// Números da trena decorativa (1 a 40 cm).
document.querySelector(".login-escala").innerHTML =
    Array.from({ length: 40 }, (_, i) => `<li>${i + 1}</li>`).join("");

mostrar.addEventListener("click", () => {
    const visivel = senha.type === "text";
    senha.type = visivel ? "password" : "text";
    mostrar.textContent = visivel ? "Mostrar" : "Ocultar";
    mostrar.setAttribute("aria-pressed", String(!visivel));
    senha.focus();
});

form.addEventListener("submit", async (e) => {
    e.preventDefault();
    erro.textContent = "";

    const login = usuario.value.trim();
    if (!login) {
        erro.textContent = "Informe o usuário.";
        usuario.focus();
        return;
    }
    if (!senha.value) {
        erro.textContent = "Informe a senha.";
        senha.focus();
        return;
    }

    entrar.disabled = true;
    entrar.textContent = "Entrando…";

    const result = await lib.post("/login", { login, senha: senha.value });

    if (result.ok) {
        window.location.href = "/inicio/index.html";
        return;
    }

    // O servidor não revela se o erro foi no usuário ou na senha.
    erro.textContent = result.message;

    entrar.disabled = false;
    entrar.textContent = "Entrar";
    senha.select();
});
