"use strict";

const $ = id => document.getElementById(id);

let editingId = null;
let searchTimer = null;
let toastTimer = null;


async function api(path, options = {}) {
    const response = await fetch(path, {
        headers: { "Content-Type": "application/json" },
        ...options
    });
    const text = await response.text();
    let data = null;
    if (text) {
        try {
            data = JSON.parse(text);
        } catch (e) {
            data = null;
        }
    }
    if (!response.ok) {
        throw new Error((data && data.error) || `Ошибка HTTP ${response.status}`);
    }
    return data;
}

async function loadList() {
    const query = $("searchInput").value.trim();
    const by = $("searchBy").value;
    const url = query ? `/api/abonents?${by}=${encodeURIComponent(query)}` : "/api/abonents";
    try {
        const list = await api(url);
        render(list, query !== "");
    } catch (error) {
        $("count").textContent = "";
        $("content").replaceChildren(el("div", "empty", "Не удалось загрузить данные: " + error.message));
    }
}

function el(tag, className, text) {
    const element = document.createElement(tag);
    if (className) element.className = className;
    if (text !== undefined) element.textContent = text;
    return element;
}

function render(list, searching) {
    $("count").textContent = searching ? `Найдено: ${list.length}` : `Всего абонентов: ${list.length}`;

    if (list.length === 0) {
        $("content").replaceChildren(
            el("div", "empty", searching ? "Ничего не найдено" : "Справочник пуст. Добавьте первого абонента."));
        return;
    }

    const table = el("table");
    const headRow = el("tr");
    for (const title of ["Фамилия", "Имя", "Телефоны", ""]) {
        headRow.append(el("th", "", title));
    }
    const head = el("thead");
    head.append(headRow);
    table.append(head);

    const body = el("tbody");
    for (const abonent of list) {
        const phonesCell = el("td");
        for (const phone of abonent.phones) {
            phonesCell.append(el("span", "phone", phone));
        }

        const editBtn = el("button", "btn small", "Изменить");
        editBtn.type = "button";
        editBtn.addEventListener("click", () => openDialog(abonent));

        const deleteBtn = el("button", "btn small danger", "Удалить");
        deleteBtn.type = "button";
        deleteBtn.addEventListener("click", () => removeAbonent(abonent));

        const actionsCell = el("td", "actions");
        actionsCell.append(editBtn, deleteBtn);

        const who = el("div", "who");
        who.append(el("span", "avatar", abonent.surname.charAt(0).toUpperCase()), el("span", "", abonent.surname));
        const surnameCell = el("td");
        surnameCell.append(who);

        const row = el("tr");
        row.append(surnameCell, el("td", "", abonent.name), phonesCell, actionsCell);
        body.append(row);
    }
    table.append(body);
    $("content").replaceChildren(table);
}

function showToast(message, isError = false) {
    const toast = $("toast");
    toast.textContent = message;
    toast.className = isError ? "toast error" : "toast";
    toast.hidden = false;
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => { toast.hidden = true; }, 3000);
}


function openDialog(abonent) {
    editingId = abonent ? abonent.id : null;
    $("dialogTitle").textContent = abonent ? "Редактирование абонента" : "Новый абонент";
    $("surname").value = abonent ? abonent.surname : "";
    $("name").value = abonent ? abonent.name : "";
    const phones = abonent ? abonent.phones : [];
    ["phone1", "phone2", "phone3"].forEach((id, i) => { $(id).value = phones[i] || ""; });
    $("formError").hidden = true;
    $("dialog").showModal();
    $("surname").focus();
}

async function saveAbonent(event) {
    event.preventDefault();
    const isNew = editingId === null;
    const body = {
        surname: $("surname").value,
        name: $("name").value,
        phones: ["phone1", "phone2", "phone3"].map(id => $(id).value.trim()).filter(phone => phone !== "")
    };
    try {
        await api(isNew ? "/api/abonents" : `/api/abonents/${editingId}`, {
            method: isNew ? "POST" : "PUT",
            body: JSON.stringify(body)
        });
        $("dialog").close();
        showToast(isNew ? "Абонент добавлен" : "Изменения сохранены");
        await loadList();
    } catch (error) {
        $("formError").textContent = error.message;
        $("formError").hidden = false;
    }
}

async function removeAbonent(abonent) {
    if (!confirm(`Удалить абонента ${abonent.surname} ${abonent.name}?`)) return;
    try {
        await api(`/api/abonents/${abonent.id}`, { method: "DELETE" });
        showToast("Абонент удалён");
        await loadList();
    } catch (error) {
        showToast(error.message, true);
    }
}

$("addBtn").addEventListener("click", () => openDialog(null));
$("cancelBtn").addEventListener("click", () => $("dialog").close());
$("form").addEventListener("submit", saveAbonent);

$("searchForm").addEventListener("submit", event => {
    event.preventDefault();
    loadList();
});

$("searchInput").addEventListener("input", () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(loadList, 250);
});

$("searchBy").addEventListener("change", () => {
    $("searchInput").placeholder = $("searchBy").value === "phone" ? "Введите номер или его часть..." : "Введите фамилию...";
    loadList();
});

$("resetBtn").addEventListener("click", () => {
    $("searchInput").value = "";
    loadList();
});

loadList();