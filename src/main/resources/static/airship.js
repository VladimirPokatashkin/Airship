const $ = (id) => document.getElementById(id);
const editor = $("editor");
const editorForm = $("editor-form");
const detail = $("detail");
const detailForm = $("detail-form");
const confirmDialog = $("confirm");
const gallery = $("gallery");
const galleryState = $("gallery-state");
const order = $("order");
const state = {
	collections: [],
	collectionsError: false,
	collectionId: null,
	query: "",
	sort: order.value,
	page: 0,
};

const number = new Intl.NumberFormat("ru");
const plural = new Intl.PluralRules("ru");
const mediaLabels = { one: "материал", few: "материала", many: "материалов" };
const extensions = { "image/jpeg": "jpg", "image/png": "png", "image/gif": "gif", "video/mp4": "mp4" };
const maxSizes = { jpg: 20, jpeg: 20, png: 20, gif: 20, mp4: 500 };

let galleryRequest;
let collectionRequest;
let detailRequest;
let editorContext;
let detailContext;
let confirmAction;
let toastTimer;

function element(tag, className = "", description = "") {
	const node = document.createElement(tag);
	node.className = className;
	node.textContent = description;
	return node;
}

function icon(name, className = "icon") {
	const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
	const use = document.createElementNS(svg.namespaceURI, "use");
	svg.setAttribute("class", className);
	svg.setAttribute("aria-hidden", "true");
	use.setAttribute("href", "#i-" + name);
	svg.append(use);
	return svg;
}

function button(label, className, action) {
	const node = element("button", className, label);
	node.type = "button";
	node.addEventListener("click", action);
	return node;
}

function url(path, params) {
	const query = new URLSearchParams(params);
	return query.size ? path + "?" + query : path;
}

async function request(path, { method = "GET", data, signal } = {}) {
	const options = { method, signal };
	if (data instanceof FormData) {
		options.body = data;
	} else if (data !== undefined) {
		options.headers = { "Content-Type": "application/json" };
		options.body = JSON.stringify(data);
	}
	const response = await fetch(path, options);
	if (!response.ok) {
		const messages = {
			400: "Проверьте введённые данные.",
			404: "Запись не найдена. Возможно, её уже удалили.",
			413: "Файл превышает допустимый размер.",
			415: "Этот формат файла не поддерживается.",
		};
		throw new Error(messages[response.status] || "Сервер не смог выполнить запрос. Повторите попытку.");
	}
	return response.headers.get("content-type")?.includes("json") ? response.json() : undefined;
}

function errorMessage(error) {
	return error instanceof TypeError ? "Не удалось связаться с сервером. Проверьте подключение." : error.message;
}

function showError(id, message = "") {
	const node = $(id);
	node.textContent = message;
	node.hidden = !message;
}

function toast(message) {
	clearTimeout(toastTimer);
	$("toast").textContent = message;
	toastTimer = setTimeout(() => { $("toast").textContent = ""; }, 4200);
}

function showEmpty(symbol, title, explanation, actionLabel, action) {
	const panel = element("div", "empty");
	const art = element("span", "empty-art");
	art.append(icon(symbol));
	panel.append(art, element("h2", "", title), element("p", "", explanation));
	if (actionLabel) panel.append(button(actionLabel, "button secondary", action));
	galleryState.replaceChildren(panel);
	galleryState.hidden = false;
}

function showLoading() {
	const skeleton = element("div", "skeleton-grid");
	skeleton.setAttribute("aria-hidden", "true");
	skeleton.append(element("span"), element("span"), element("span"));
	galleryState.replaceChildren(skeleton);
	galleryState.hidden = false;
}

function mediaCard(media) {
	const isVideo = media.contentType.startsWith("video/");
	const name = media.name || "Без названия";
	const item = element("li");
	const card = button("", "media-card", () => openMedia(media));
	card.dataset.mediaId = media.id;
	const thumbnail = element("span", isVideo ? "thumbnail thumbnail-video" : "thumbnail");
	thumbnail.append(icon(isVideo ? "video" : "image"));
	if (!isVideo) {
		const image = element("img");
		image.loading = "lazy";
		image.decoding = "async";
		image.alt = "";
		image.addEventListener("error", () => image.remove(), { once: true });
		image.src = url("/media", { id: media.id });
		thumbnail.append(image);
	}
	const text = element("span", "media-card-text");
	const title = element("span", "media-name", name);
	title.title = name;
	text.append(title, element("span", "media-kind", isVideo ? "Видео" : "Изображение"));
	card.append(thumbnail, text);
	item.append(card);
	return item;
}

async function loadGallery() {
	galleryRequest?.abort();
	const controller = new AbortController();
	galleryRequest = controller;
	const { collectionId, query, sort, page } = state;
	const params = { page, size: 20 };
	let path = collectionId === null ? "/media" : "/collections/" + collectionId + "/media";
	if (query) {
		path = "/media/search";
		params.query = query;
		if (collectionId !== null) params.collectionId = collectionId;
	} else {
		params.sort = sort;
	}
	const address = new URL(url(path, params), location.origin);
	if (!query && sort.startsWith("name,")) address.searchParams.append("sort", "id,desc");

	gallery.hidden = true;
	$("pagination").hidden = true;
	$("main").setAttribute("aria-busy", "true");
	galleryState.removeAttribute("aria-busy");
	$("result-count").textContent = "Загрузка…";
	showLoading();
	try {
		const { content, page: pagination } = await request(address, { signal: controller.signal });
		if (controller.signal.aborted) return;
		const { totalPages, totalElements } = pagination;
		const lastPage = Math.max(0, totalPages - 1);
		if (page > lastPage) {
			state.page = lastPage;
			return loadGallery();
		}
		const count = number.format(totalElements) + " " + mediaLabels[plural.select(totalElements)];
		$("result-count").textContent = query ? "Найдено: " + count : count;
		if (content.length) {
			gallery.replaceChildren(...content.map(mediaCard));
			gallery.hidden = false;
			galleryState.hidden = true;
		} else if (query) {
			showEmpty("search", "Ничего не найдено", "Попробуйте изменить запрос или очистите поиск.", "Очистить поиск", clearSearch);
		} else if (collectionId !== null) {
			showEmpty("folder", "Коллекция пуста", "Откройте карточку материала в архиве и отметьте эту коллекцию.", "Открыть архив", () => selectCollection(null));
		} else {
			showEmpty("image", "Архив пока пуст", "Загрузите фотографию или видео, чтобы добавить первый материал.", "Загрузить файл", openUpload);
		}
		$("pagination").hidden = totalPages < 2;
		$("prev").disabled = page === 0;
		$("next").disabled = page >= lastPage;
		$("page-number").textContent = number.format(page + 1) + " из " + number.format(totalPages);
	} catch (error) {
		if (controller.signal.aborted) return;
		$("result-count").textContent = "";
		showEmpty("alert", "Не удалось открыть материалы", errorMessage(error), "Повторить", loadGallery);
	} finally {
		if (galleryRequest === controller) $("main").setAttribute("aria-busy", "false");
	}
}

function renderCollections() {
	const entries = state.collections.map(({ id, name }) => {
		const entry = button("", "nav-item", () => selectCollection(id));
		entry.append(icon("folder"), element("span", "", name));
		entry.title = name;
		if (state.collectionId === id) entry.setAttribute("aria-current", "page");
		return entry;
	});
	if (state.collectionsError) {
		entries.push(button("Повторить загрузку", "nav-item sidebar-retry", loadCollections));
	} else if (!entries.length) {
		entries.push(element("p", "nav-hint", "Пока нет коллекций"));
	}
	$("collections").replaceChildren(...entries);
	if (state.collectionId === null) $("all-media").setAttribute("aria-current", "page");
	else $("all-media").removeAttribute("aria-current");
}

async function loadCollections() {
	try {
		state.collections = await request("/collections");
		state.collectionsError = false;
	} catch {
		state.collectionsError = true;
	}
	renderCollections();
}

function setMenu(open) {
	$("sidebar").classList.toggle("is-open", open);
	$("menu-button").setAttribute("aria-expanded", String(open));
}

function renderScope(collection) {
	const scoped = state.collectionId !== null;
	$("page-title").textContent = scoped ? collection?.name || "Коллекция" : "Все материалы";
	$("section-label").textContent = scoped ? "Коллекция" : "Медиаархив";
	const description = $("page-description");
	description.textContent = collection?.description || "";
	description.hidden = !description.textContent;
	$("query").placeholder = scoped ? "Поиск в коллекции" : "Поиск по архиву";
	$("edit-collection").hidden = !scoped;
	$("edit-collection").disabled = !collection;
}

async function showScope() {
	collectionRequest?.abort();
	const id = state.collectionId;
	renderScope();
	if (id === null) return;
	renderScope(state.collections.find((collection) => collection.id === id));
	const controller = new AbortController();
	collectionRequest = controller;
	try {
		const collection = await request(url("/collections", { id }), { signal: controller.signal });
		if (!controller.signal.aborted) renderScope(collection);
	} catch (error) {
		if (!controller.signal.aborted) toast(errorMessage(error));
	}
}

function selectCollection(id, { focus = true } = {}) {
	state.collectionId = id;
	state.query = "";
	state.page = 0;
	$("query").value = "";
	updateSearchControls();
	setMenu(false);
	renderCollections();
	showScope();
	loadGallery();
	if (focus) $("page-title").focus();
}

function updateSearchControls() {
	$("clear-search").hidden = !$("query").value && !state.query;
	order.disabled = Boolean(state.query);
	order.value = state.query ? "relevance" : state.sort;
}

function runSearch(query) {
	state.query = query.trim();
	state.page = 0;
	updateSearchControls();
	loadGallery();
}

function clearSearch() {
	$("query").value = "";
	runSearch("");
	$("query").focus();
}

function runPage(delta) {
	state.page += delta;
	loadGallery();
	$("page-title").focus();
	$("page-title").scrollIntoView({ block: "nearest" });
}

function setBusy(dialog, busy) {
	dialog.dataset.busy = String(busy);
	for (const control of dialog.querySelectorAll("button")) {
		if (busy) {
			if (!control.disabled) {
				control.disabled = true;
				control.dataset.pending = "";
			}
		} else if ("pending" in control.dataset) {
			control.disabled = false;
			delete control.dataset.pending;
		}
	}
}

function formValues(form, errorId) {
	const fields = form.elements;
	const name = fields.name.value.trim();
	if (!name) {
		showError(errorId, "Введите название.");
		fields.name.focus();
		return null;
	}
	return { name, description: fields.description.value.trim() };
}

function openEditor(mode, collection = null) {
	editorForm.reset();
	editorContext = { mode, collection, file: null };
	const uploading = mode === "upload";
	$("editor-title").textContent = uploading ? "Загрузка файла" : collection ? "Редактирование коллекции" : "Новая коллекция";
	$("editor-submit").textContent = uploading ? "Загрузить" : "Сохранить";
	$("file-field").hidden = !uploading;
	$("file").disabled = !uploading;
	$("delete-collection").hidden = !collection;
	editorForm.elements.name.value = collection?.name || "";
	editorForm.elements.description.value = collection?.description || "";
	$("file-label").textContent = "Выберите файл или перетащите его сюда";
	showError("editor-error");
	editor.showModal();
	(uploading ? $("file") : $("name")).focus();
}

function openUpload() {
	openEditor("upload");
}

function chooseFile(file) {
	editorContext.file = file;
	$("file-label").textContent = file?.name || "Выберите файл или перетащите его сюда";
	showError("editor-error");
	if (file && !editorForm.elements.name.value.trim()) {
		editorForm.elements.name.value = file.name.replace(/\.[^.]+$/, "").slice(0, 255);
	}
}

function validateFile(file) {
	if (!file?.size) return "Выберите непустой файл.";
	const extension = extensions[file.type] || file.name.toLowerCase().split(".").pop();
	const limit = Object.hasOwn(maxSizes, extension) ? maxSizes[extension] : null;
	if (!limit) return "Выберите файл JPEG, PNG, GIF или MP4.";
	if (file.size > limit * 1024 * 1024) return "Максимальный размер файла — " + limit + " МБ.";
	return "";
}

async function saveEditor(event) {
	event.preventDefault();
	showError("editor-error");
	const { mode, collection, file } = editorContext;
	const uploading = mode === "upload";
	if (uploading) {
		const failure = validateFile(file);
		if (failure) {
			showError("editor-error", failure);
			$("file").focus();
			return;
		}
	}
	const fields = formValues(editorForm, "editor-error");
	if (!fields) return;
	setBusy(editor, true);
	$("editor-submit").textContent = uploading ? "Загрузка…" : "Сохранение…";
	try {
		if (uploading) {
			const data = new FormData();
			data.set("file", file);
			data.set("name", fields.name);
			data.set("description", fields.description);
			await request("/media", { method: "POST", data });
			editor.close();
			selectCollection(null);
			toast("Файл загружен");
		} else {
			await request(collection ? url("/collections/id", { id: collection.id }) : "/collections", {
				method: collection ? "PATCH" : "POST",
				data: collection ? fields : { ...fields, mediaIds: [] },
			});
			editor.close();
			await loadCollections();
			if (collection && state.collectionId === collection.id) await showScope();
			toast(collection ? "Коллекция обновлена" : "Коллекция создана");
		}
	} catch (error) {
		showError("editor-error", errorMessage(error));
	} finally {
		setBusy(editor, false);
		$("editor-submit").textContent = uploading ? "Загрузить" : "Сохранить";
	}
}

async function openCollectionEditor() {
	const id = state.collectionId;
	try {
		const collection = await request(url("/collections", { id }));
		if (state.collectionId === id && !editor.open) openEditor("collection", { ...collection, id });
	} catch (error) {
		toast(errorMessage(error));
	}
}

function renderPreview(media) {
	const preview = $("preview");
	const isVideo = media.contentType.startsWith("video/");
	const viewer = element(isVideo ? "video" : "img");
	if (isVideo) {
		viewer.controls = true;
		viewer.playsInline = true;
		viewer.preload = "metadata";
		viewer.setAttribute("aria-label", media.name || "Видео");
	} else {
		viewer.alt = media.name || "Изображение";
	}
	viewer.addEventListener("error", () => {
		preview.replaceChildren(element("p", "", "Не удалось открыть файл в браузере."));
	}, { once: true });
	viewer.src = url("/media", { id: media.id });
	preview.replaceChildren(viewer);
}

function renderMediaInfo() {
	const { id, name, description, contentType } = detailContext;
	const title = name || "Без названия";
	$("detail-title").textContent = title;
	const descriptionNode = $("detail-description");
	descriptionNode.textContent = description || "";
	descriptionNode.hidden = !description;
	const download = $("download");
	download.href = url("/media", { id });
	const extension = extensions[contentType];
	download.download = extension && !title.toLowerCase().endsWith("." + extension) ? title + "." + extension : title;
	const viewer = $("preview").firstElementChild;
	if (viewer instanceof HTMLImageElement) viewer.alt = title;
	if (viewer instanceof HTMLVideoElement) viewer.setAttribute("aria-label", title);
}

function renderMemberships() {
	const list = $("membership-list");
	const memberships = state.collections.map(({ id, name }) => {
		const label = element("label", "membership");
		const input = element("input");
		input.type = "checkbox";
		input.checked = detailContext.collectionIds.includes(id);
		input.addEventListener("change", () => updateMembership(id, input));
		label.append(input, element("span", "", name));
		return label;
	});
	if (state.collectionsError) {
		memberships.push(button("Повторить загрузку коллекций", "button secondary", async () => {
			await loadCollections();
			if (detail.open) renderMemberships();
		}));
	} else if (!memberships.length) {
		memberships.push(element("p", "muted", "Создайте коллекцию в боковом меню."));
	}
	list.replaceChildren(...memberships);
	$("memberships").hidden = false;
}

async function openMedia(media) {
	detailRequest?.abort();
	const controller = new AbortController();
	detailRequest = controller;
	detailContext = media;
	detailForm.hidden = true;
	$("edit-media").hidden = false;
	$("edit-media").disabled = true;
	$("delete-media").disabled = true;
	$("memberships").hidden = true;
	showError("detail-error");
	renderPreview(media);
	renderMediaInfo();
	detail.showModal();
	try {
		const metadata = await request(url("/media/metadata", { id: media.id }), { signal: controller.signal });
		if (controller.signal.aborted) return;
		detailContext = { ...media, ...metadata };
		renderMediaInfo();
		renderMemberships();
		$("edit-media").disabled = false;
		$("delete-media").disabled = false;
	} catch (error) {
		if (!controller.signal.aborted) showError("detail-error", errorMessage(error));
	}
}

function editMedia() {
	const { name, description } = detailContext;
	detailForm.elements.name.value = name || "";
	detailForm.elements.description.value = description || "";
	$("detail-description").hidden = true;
	detailForm.hidden = false;
	$("edit-media").hidden = true;
	showError("detail-error");
	detailForm.elements.name.focus();
}

function cancelMediaEdit() {
	detailForm.hidden = true;
	$("edit-media").hidden = false;
	$("detail-description").hidden = !detailContext.description;
	showError("detail-error");
	$("edit-media").focus();
}

async function saveMedia(event) {
	event.preventDefault();
	showError("detail-error");
	const fields = formValues(detailForm, "detail-error");
	if (!fields) return;
	setBusy(detail, true);
	$("memberships").disabled = true;
	let saved = false;
	try {
		await request(url("/media", { id: detailContext.id }), { method: "PATCH", data: fields });
		Object.assign(detailContext, fields);
		renderMediaInfo();
		saved = true;
		loadGallery();
	} catch (error) {
		showError("detail-error", errorMessage(error));
	} finally {
		setBusy(detail, false);
		$("memberships").disabled = false;
	}
	if (saved) cancelMediaEdit();
}

async function updateMembership(collectionId, input) {
	const shouldAdd = input.checked;
	const { id, collectionIds } = detailContext;
	showError("detail-error");
	setBusy(detail, true);
	$("memberships").disabled = true;
	try {
		await request("/collections/" + collectionId + "/media/" + id, { method: shouldAdd ? "PUT" : "DELETE" });
		detailContext.collectionIds = shouldAdd
			? [...collectionIds, collectionId]
			: collectionIds.filter((member) => member !== collectionId);
		if (state.collectionId === collectionId) loadGallery();
	} catch (error) {
		input.checked = !shouldAdd;
		showError("detail-error", errorMessage(error));
	} finally {
		setBusy(detail, false);
		$("memberships").disabled = false;
		input.focus();
	}
}

function askConfirmation(title, description, action) {
	$("confirm-title").textContent = title;
	$("confirm-description").textContent = description;
	showError("confirm-error");
	confirmAction = action;
	confirmDialog.showModal();
}

async function confirmDeletion() {
	setBusy(confirmDialog, true);
	showError("confirm-error");
	try {
		const afterDelete = await confirmAction();
		confirmDialog.close();
		await afterDelete();
	} catch (error) {
		showError("confirm-error", errorMessage(error));
	} finally {
		setBusy(confirmDialog, false);
	}
}

$("confirm-action").addEventListener("click", confirmDeletion);
$("delete-media").addEventListener("click", () => {
	const { id, name } = detailContext;
	askConfirmation("Удалить материал?", "Файл «" + (name || "Без названия") + "» будет удалён из архива и всех коллекций.", async () => {
		await request(url("/media", { id }), { method: "DELETE" });
		return () => {
			detail.close();
			$("page-title").focus();
			loadGallery();
			toast("Материал удалён");
		};
	});
});
$("delete-collection").addEventListener("click", () => {
	const { id, name } = editorContext.collection;
	askConfirmation("Удалить коллекцию?", "Коллекция «" + name + "» будет удалена. Её материалы останутся в архиве.", async () => {
		await request(url("/collections", { id }), { method: "DELETE" });
		return async () => {
			editor.close();
			selectCollection(null);
			await loadCollections();
			toast("Коллекция удалена");
		};
	});
});

for (const dialog of [editor, detail, confirmDialog]) {
	for (const close of dialog.querySelectorAll(".close-dialog")) {
		close.addEventListener("click", () => dialog.close());
	}
	dialog.addEventListener("cancel", (event) => {
		if (dialog.dataset.busy === "true") event.preventDefault();
	});
}
detail.addEventListener("close", () => {
	detailRequest?.abort();
	$("preview").replaceChildren();
	const opener = gallery.querySelector('[data-media-id="' + detailContext.id + '"]');
	(!gallery.hidden && opener ? opener : $("page-title")).focus();
});

$("all-media").addEventListener("click", () => selectCollection(null));
$("brand").addEventListener("click", () => selectCollection(null));
$("upload").addEventListener("click", openUpload);
$("new-collection").addEventListener("click", () => openEditor("collection"));
$("edit-collection").addEventListener("click", openCollectionEditor);
$("edit-media").addEventListener("click", editMedia);
$("cancel-media-edit").addEventListener("click", cancelMediaEdit);
editorForm.addEventListener("submit", saveEditor);
detailForm.addEventListener("submit", saveMedia);

$("file").addEventListener("change", (event) => chooseFile(event.target.files[0]));
const picker = $("file-picker");
picker.addEventListener("dragover", (event) => {
	event.preventDefault();
	if (editor.dataset.busy !== "true") picker.classList.add("is-dragging");
});
picker.addEventListener("dragleave", () => picker.classList.remove("is-dragging"));
picker.addEventListener("drop", (event) => {
	event.preventDefault();
	picker.classList.remove("is-dragging");
	if (editor.dataset.busy === "true") return;
	if (event.dataTransfer.files.length !== 1) {
		showError("editor-error", "Перетащите один файл.");
		return;
	}
	chooseFile(event.dataTransfer.files[0]);
});

$("search-form").addEventListener("submit", (event) => {
	event.preventDefault();
	runSearch($("query").value);
});
$("query").addEventListener("input", () => {
	if (!$("query").value && state.query) runSearch("");
	else updateSearchControls();
});
$("clear-search").addEventListener("click", clearSearch);
order.addEventListener("change", () => {
	state.sort = order.value;
	state.page = 0;
	loadGallery();
});
$("prev").addEventListener("click", () => runPage(-1));
$("next").addEventListener("click", () => runPage(1));

$("menu-button").addEventListener("click", () => {
	const open = !$("sidebar").classList.contains("is-open");
	setMenu(open);
	if (open) $("all-media").focus();
});
document.addEventListener("click", (event) => {
	if (!$("sidebar").contains(event.target) && !$("menu-button").contains(event.target)) setMenu(false);
});
document.addEventListener("keydown", (event) => {
	if (event.key === "Escape" && $("sidebar").classList.contains("is-open") && !document.querySelector("dialog[open]")) {
		setMenu(false);
		$("menu-button").focus();
	}
});

loadCollections();
loadGallery();
