function safeLocale(locale) {
    const supportedLocales = ['en', 'es', 'fr', 'de', 'it', 'pt', 'ru']; // los que sepas que tenés disponibles
    if (!locale || typeof locale !== 'string')
        return 'en';
    const norm = locale.toLowerCase().split(/[-_]/)[0]; // e.g. "es-AR" / "es_AR" → "es"
    return supportedLocales.includes(norm) ? norm : 'en';
}

function postToIframe(url, data, target) {
    $('body').append('<form action="' + url + '" method="post" target="' + target + '" id="postToIframe"></form>');
    $.each(data, function (n, v) {
        $('#postToIframe').append('<input type="hidden" name="' + n + '" value="' + v + '" />');
    });
    $('#postToIframe').submit().remove();
}

function appendScript(filepath) {
    if ($('script[src="' + filepath + '"]').length > 0)
        return;
    var ele = document.createElement('script');
    ele.setAttribute("type", "text/javascript");
    ele.setAttribute("src", filepath);
    $('head').append(ele);
}

function appendStyle(filepath) {
    if ($('link[href="' + filepath + '"]').length > 0)
        return;
    var ele = document.createElement('link');
    ele.setAttribute("type", "text/css");
    ele.setAttribute("rel", "Stylesheet");
    ele.setAttribute("href", filepath);
    $('head').append(ele);
}

function isMobile() {
    return /Android|webOS|iPhone|iPad|iPod|BlackBerry|IEMobile|Opera Mini/i.test(navigator.userAgent);
}

(function ($) {
    $.fn.uniqueId = function () {
        this.each(function () {
            $(this).attr("id", 'jpm-' + Math.random().toString(36).substr(2, 9));
        });
        return this;
    };

}(jQuery));


function supports_html5_storage() {
    try {
        return 'localStorage' in window && window['localStorage'] !== null;
    } catch (e) {
        return false;
    }
}

function getLocalStorage() {
    return window['localStorage'];
}

/**
 * Escapes a value to be concatenated into html (content or quoted attribute).
 */
function jpmEscape(value) {
    if (value === null || typeof value === "undefined") {
        return "";
    }
    return String(value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
}

var wrapToString = function () {
    $(".inline-edit,.showObjectConverter").addClass("form-control");
    $(".to-string").each(function () {
        var $input = $("<input disabled class='form-control' type='text' />")
                .val($(this).text())
                .css("text-align", $(this).attr("data-align"));
        $(this).empty().append($input);
    });
};

var delay = (function () {
    var timer = 0;
    return function (callback, ms) {
        clearTimeout(timer);
        timer = setTimeout(callback, ms);
    };
})();

var jpmShellInitialized = false;
var jpmNavigator = {
    enabled: true,
    loading: false,
    // While true, the current navigation is handing off to a follow-up
    // navigation (immediate-operation result): keep the page blocked so there is
    // no interactive gap between the two requests.
    handoff: false
};

function initConfirm() {
    $("body").off("click.jpmConfirm", ".confirm-true").on("click.jpmConfirm", ".confirm-true", function (e) {
        e.preventDefault();
        var $href = $(this).attr("href");
        //@@ are SELECTED scoped operations
        if (!$href.includes("@@")) {
            var _this = $(this);
            _this.parents(".instance-row").addClass("highligthed-instance-row");
            jpmDialogConfirm({
                callback: function () {
                    jpmBlock();
                    $("#tmpjpmForm").remove();
                    var form = $('<form method="POST" action="' + $href + '" id="tmpjpmForm" style="display:none"></form>');
                    $("body").append(form);
                    buildAjaxJpmFormObject(form, function (data) {
                        processFormResponse(data);
                    }).submit();
                    return true;
                },
                onHide: function () {
                    _this.parents(".instance-row").removeClass("highligthed-instance-row");
                }
            });
        }
    });
}

function initMenu() {
//    document.addEventListener('swiped-right', function (e) {
//        $('.page-wrapper').toggleClass('toggled');
//    });
//    document.addEventListener('swiped-left', function (e) {
//        $('.page-wrapper').toggleClass('toggled');
//    });
    // Dropdown menu
    $('.sidebar-dropdown > a').off("click.jpmMenu").on("click.jpmMenu", function () {
        $('.sidebar-submenu').slideUp(200);
        if ($(this).parent().hasClass('active')) {
            $('.sidebar-dropdown').removeClass('active');
            $(this).parent().removeClass('active');
        } else {
            $('.sidebar-dropdown').removeClass('active');
            $(this).next('.sidebar-submenu').slideDown(200);
            $(this).parent().addClass('active');
        }
    });

    //toggle sidebar
    $('#toggle-sidebar').off("click.jpmMenu").on("click.jpmMenu", function () {
        $('.page-wrapper').toggleClass('toggled');
        if (!isMobile()) {
            $("#search-menu").trigger("focus");
        }
    });

    // bind hover if pinned is initially enabled
    if ($('.page-wrapper').hasClass('pinned')) {
        $('#sidebar').hover(
                function () {
                    $('.page-wrapper').addClass('sidebar-hovered');
                },
                function () {
                    $('.page-wrapper').removeClass('sidebar-hovered');
                }
        );
    }

    //Pin sidebar
    $('#pin-sidebar').off("click.jpmMenu").on("click.jpmMenu", function () {
        if ($('.page-wrapper').hasClass('pinned')) {
            // unpin sidebar when hovered
            $('.page-wrapper').removeClass('pinned');
            $('#sidebar').unbind('hover');
        } else {
            $('.page-wrapper').addClass('pinned');
            $('#sidebar').hover(
                    function () {
                        $('.page-wrapper').addClass('sidebar-hovered');
                    },
                    function () {
                        $('.page-wrapper').removeClass('sidebar-hovered');
                    }
            );
        }
        $(':focus').blur();
    });

    //toggle sidebar overlay
    $('#overlay').off("click.jpmMenu").on("click.jpmMenu", function () {
        $('.page-wrapper').toggleClass('toggled');
    });
    //custom scroll bar is only used on desktop
    if (!isMobile()) {
        $('.sidebar-content').mCustomScrollbar({
            axis: 'y',
            autoHideScrollbar: true,
            scrollInertia: 300
        });
        $('.sidebar-content').addClass('desktop');
    }
    if (window.matchMedia("(max-width: 767px)").matches) {
        $('.page-wrapper').removeClass("toggled");
    }
    document.addEventListener("DOMContentLoaded", function () {
        /////// Prevent closing from click inside dropdown
        document.querySelectorAll('.dropdown-menu').forEach(function (element) {
            element.addEventListener('click', function (e) {
                e.stopPropagation();
            });
        });
        // make it as accordion for smaller screens
        if (window.innerWidth < 992) {
            // close all inner dropdowns when parent is closed
            document.querySelectorAll('.navbar .dropdown').forEach(function (everydropdown) {
                everydropdown.addEventListener('hidden.bs.dropdown', function () {
                    this.querySelectorAll('.submenu').forEach(function (everysubmenu) {
                        everysubmenu.style.display = 'none';
                    });
                });
            });
        }
    });
    // DOMContentLoaded  end
}

$(window).on("unload", function () {
    $("#loading-div").fadeIn();
});

function initFunctions() {
    $.each(PM_onLoadFunctions, function () {
        try {
            this();
        } catch (e) {
            console.log(e.stack);
            alert("Error: " + e);
        }
    });
}

var uniqBy = function (ary, key) {
    var seen = {};
    return ary.filter(function (elem) {
        var k = key(elem);
        return (seen[k] === 1) ? 0 : seen[k] = 1;
    });
};

function normalizeUrl(url) {
    return new URL(url, window.location.origin).toString();
}

// Removes jQuery's "_=<timestamp>" cache-busting parameter (added by ajax
// requests with cache:false). Without this it leaks into the pushState URL,
// polluting document.location.href and breaking exact-match comparisons such
// as the favorite detection (item.link === document.location.href).
function stripCacheBuster(url) {
    try {
        var u = new URL(url, window.location.origin);
        u.searchParams.delete("_");
        return u.toString();
    } catch (e) {
        return url;
    }
}

function isJpmNavigableLink(link) {
    if (!link || !link.href) {
        return false;
    }
    var href = link.getAttribute("href");
    if (!href || href === "#" || href.startsWith("javascript:") || href.startsWith("mailto:") || href.startsWith("tel:")) {
        return false;
    }
    if (link.dataset && link.dataset.jpmNoAjax === "true") {
        return false;
    }
    if (link.hasAttribute("download")) {
        return false;
    }
    if (link.target && link.target !== "" && link.target !== "_self") {
        return false;
    }
    var url = new URL(link.href, window.location.origin);
    if (url.origin !== window.location.origin) {
        return false;
    }
    if (url.pathname === "/login" || url.pathname === "/logout" || url.pathname.endsWith("/login") || url.pathname.endsWith("/logout")) {
        return false;
    }
    if (url.pathname.indexOf("/static/") >= 0 || url.pathname.indexOf("/download/") >= 0 || url.pathname.indexOf("downloadAttachment") >= 0) {
        return false;
    }
    if (url.pathname.endsWith("/xls") || url.pathname.endsWith("/toExcel") || url.pathname.endsWith("/toPdf")) {
        return false;
    }
    if (url.pathname.indexOf(getContextPath().replace(window.location.origin, "").replace(/\/$/, "")) !== 0) {
        return false;
    }
    if (/\.(pdf|xls|xlsx|csv|zip|png|jpg|jpeg|gif)$/i.test(url.pathname)) {
        return false;
    }
    return true;
}

function executeBodyScripts(doc) {
    PM_onLoadFunctions = [];
    $(document.body).find("#globalMessage").remove();
    var importedGlobalMessage = doc.querySelector("#globalMessage");
    if (importedGlobalMessage) {
        document.body.appendChild(document.importNode(importedGlobalMessage, true));
    }
    $(doc.body).find("script").each(function () {
        if (this.src) {
            appendScript(this.src);
        } else {
            $.globalEval(this.text || this.textContent || this.innerHTML || "");
        }
    });
}

function refreshRecentMenu() {
    if (!currentUser || currentUser === '') {
        return;
    }
    var $recentMenu = $("#userNavRecent").find(".dropdown-menu");
    if ($recentMenu.length === 0) {
        return;
    }
    $recentMenu.empty();
    var url = $(location).attr('href');
    if (url.match(/#$/)) {
        return;
    }
    var name = "JPM_RECENT";
    var _recentArray = $.cookie(name);
    var recentArray = new Array();
    if (typeof _recentArray !== "undefined" && _recentArray !== "") {
        try {
            recentArray = JSON.parse(_recentArray);
        } catch (e) {
            recentArray = new Array();
        }
    }
    var array = Array.prototype.slice.call(recentArray);
    if (array.length >= 10) {
        array.shift();
    }
    var title = document.title;
    title = title.indexOf("- ") >= 0 ? title.substring(title.indexOf("- ") + 1) : title;
    array.push({'url': url, 'title': title});
    var finalArray = uniqBy(array, JSON.stringify);
    $.cookie(name, JSON.stringify(finalArray), {path: '/'});
    $.each(finalArray, function (i, item) {
        var html = '<li><a class="dropdown-item" href="' + jpmEscape(item.url) + '">';
        html += '<div class="notification-content">';
        html += '<div class="content"><div class="notification-detail">' + jpmEscape(item.title) + '</div></div></div></a></li>';
        $recentMenu.append(html);
    });
}

function refreshFavoriteMenu() {
    $("#removeFavoriteLink,#addFavoriteLink,#copyPageLink,#openInNewTabLink").remove();
    var $favoriteMenu = $("#userNavFavorite").find(".dropdown-menu");
    if ($favoriteMenu.length > 0) {
        $favoriteMenu.empty();
    }
    if (!currentUser || currentUser === '' || !ROLE_USER_FAVORITE) {
        return;
    }
    $.getJSON(getContextPath() + "jpm/favorites", function (data) {
        var isFav = false;
        var currentHref = stripCacheBuster(document.location.href);
        $.each(data, function (i, item) {
            var html = '<li><a class="dropdown-item" href="' + jpmEscape(item.link) + '" data-id="fav' + jpmEscape(item.id) + '">';
            html += '<div class="content"><div class="notification-detail">' + jpmEscape(item.title) + '</div></div></div></a></li>';
            if (stripCacheBuster(item.link) === currentHref) {
                isFav = true;
            } else {
                $favoriteMenu.append(html);
            }
        });
        if (isFav) {
            appendFavoriteLink('<a id="removeFavoriteLink" style="color: goldenrod" href="#" title="' + messages["jpm.usernav.removefavorite"] + '"><i class="fas fa-star"></i></a>');
        } else {
            appendFavoriteLink('<a id="addFavoriteLink" style="color: gray" href="#" title="' + messages["jpm.usernav.addfavorite"] + '"><i class="fas fa-star"></i></a>');
        }
        appendOpenInNewTabLink();
        appendCopyPageLink();
    });
}

function copyCurrentLocationToClipboard() {
    if (navigator.clipboard && window.isSecureContext) {
        return navigator.clipboard.writeText(document.location.href);
    }
    return new Promise(function (resolve, reject) {
        var $tempInput = $('<input type="text">');
        $("body").append($tempInput);
        $tempInput.val(document.location.href).trigger("select");
        try {
            document.execCommand("copy");
            resolve();
        } catch (error) {
            reject(error);
        } finally {
            $tempInput.remove();
        }
    });
}

function buildCopyPageLink() {
    return '<a id="copyPageLink" href="#" title="' + messages["jpm.usernav.copylink"] + '"><i class="fas fa-link"></i></a>';
}

function buildOpenInNewTabLink() {
    return '<a id="openInNewTabLink" href="' + document.location.href + '" target="_blank" rel="noopener noreferrer" title="' + messages["jpm.usernav.opennewtab"] + '"><i class="fas fa-external-link-alt"></i></a>';
}

function ensureContentHeaderActions() {
    var $header = $("#content-header");
    if ($header.length === 0) {
        return $();
    }
    if ($header.children(".content-header-main").length === 0) {
        var $main = $('<div class="content-header-main"></div>');
        $header.children().not(".content-header-actions").appendTo($main);
        $header.prepend($main);
    }
    var $actions = $header.children(".content-header-actions");
    if ($actions.length === 0) {
        $actions = $('<div class="content-header-actions"></div>');
        $header.append($actions);
    }
    return $actions;
}

function appendCopyPageLink() {
    var $actions = ensureContentHeaderActions();
    if ($actions.length > 0 && $("#copyPageLink").length === 0) {
        $actions.append(buildCopyPageLink());
    }
}

function appendOpenInNewTabLink() {
    var $actions = ensureContentHeaderActions();
    if ($actions.length > 0 && $("#openInNewTabLink").length === 0) {
        $actions.append(buildOpenInNewTabLink());
    }
}

function appendFavoriteLink(html) {
    var $actions = ensureContentHeaderActions();
    if ($actions.length > 0) {
        $actions.prepend(html);
    }
}

function showCopyLinkFeedback(title, color) {
    var $copyLink = $("#copyPageLink");
    var $icon = $copyLink.find("i");
    $copyLink.attr("title", title);
    $copyLink.css("color", color);
    $icon.removeClass("fa-link").addClass("fa-check");
    setTimeout(function () {
        $copyLink.attr("title", messages["jpm.usernav.copylink"]);
        $copyLink.css("color", "gray");
        $icon.removeClass("fa-check").addClass("fa-link");
    }, 1500);
}

function closeTransientUi() {
    // Bootstrap popovers created from jQuery plugin calls.
    $("[aria-describedby]").each(function () {
        try {
            $(this).popover('dispose');
        } catch (e) {
        }
    });
    $(".popover").remove();

    // Dynamically created JPM modals and regular Bootstrap modals.
    $(".modal.show").each(function () {
        try {
            var modal = bootstrap.Modal.getInstance(this) || new bootstrap.Modal(this);
            modal.hide();
        } catch (e) {
        }
    });
    $(".modal-backdrop").remove();
    $("body").removeClass("modal-open");
    $("body").css("padding-right", "");

    // Open offcanvas panels.
    $(".offcanvas.show").each(function () {
        try {
            var offcanvas = bootstrap.Offcanvas.getInstance(this) || new bootstrap.Offcanvas(this);
            offcanvas.hide();
        } catch (e) {
        }
    });
    $(".offcanvas-backdrop").remove();

    // Open dropdown menus.
    $(".dropdown-toggle.show").each(function () {
        try {
            var dropdown = bootstrap.Dropdown.getInstance(this) || new bootstrap.Dropdown(this);
            dropdown.hide();
        } catch (e) {
        }
    });
    $(".dropdown-menu.show").removeClass("show");
    $("#searchDropdown .dropdown-menu").remove();
    $("#search-menu").val("");
}

function normalizeBodyOverlayState() {
    $(".modal-backdrop").remove();
    $(".offcanvas-backdrop").remove();
    $("body").removeClass("modal-open");
    $("body").css("padding-right", "");
    $("body").css("overflow", "");
}

function resolveRenderedPageUrl(doc, fallbackUrl) {
    var meta = doc.querySelector('meta[name="jpm-current-url"]');
    if (meta && meta.content) {
        return stripCacheBuster(normalizeUrl(meta.content));
    }
    return stripCacheBuster(normalizeUrl(fallbackUrl));
}

function initShell() {
    if (jpmShellInitialized) {
        return;
    }
    initConfirm();
    initMenu();
    $(document).off("click.jpmCopyLink", "#copyPageLink").on("click.jpmCopyLink", "#copyPageLink", function (e) {
        e.preventDefault();
        copyCurrentLocationToClipboard()
                .then(function () {
                    showCopyLinkFeedback(messages["jpm.usernav.copylink.copied"], "green");
                })
                .catch(function () {
                    showCopyLinkFeedback(messages["jpm.usernav.copylink.error"], "firebrick");
                });
    });
    $(document).off("click.jpmRemoveFavorite", "#removeFavoriteLink").on("click.jpmRemoveFavorite", "#removeFavoriteLink", function (e) {
        e.preventDefault();
        $.ajax({
            type: "POST",
            dataType: 'text',
            url: getContextPath() + "jpm/removeFavorite?url=" + stripCacheBuster(document.location.href),
            success: function () {
                refreshFavoriteMenu();
            }
        });
    });
    $(document).off("click.jpmAddFavorite", "#addFavoriteLink").on("click.jpmAddFavorite", "#addFavoriteLink", function (e) {
        e.preventDefault();
        var html = "";
        html = html + '  <div class="form-group" id="note-group">';
        html = html + '    <label for="title">' + messages["jpm.addfavorite.popupTitle"] + '</label>';
        html = html + '    <input type="text" name="title" class="form-control" id="title" placeholder="...">';
        html = html + '  </div>';
        jpmDialogConfirm({
            title: messages["jpm.usernav.addfavorite"],
            message: html,
            callback: function () {
                if ($("#note").val() === "") {
                    $("#note-group").addClass("has-error");
                    $("#note").trigger('focus');
                } else {
                    $.ajax({
                        type: "POST",
                        url: getContextPath() + "jpm/addFavorite?url=" + stripCacheBuster(document.location.href) + "&title=" + $("#title").val(),
                        success: function () {
                            refreshFavoriteMenu();
                        }
                    });
                }
                return true;
            }
        });
    });
    $(document).off("click.jpmLinkNav", "a").on("click.jpmLinkNav", "a", function (e) {
        if (e.isDefaultPrevented() || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) {
            return;
        }
        if (!isJpmNavigableLink(this)) {
            return;
        }
        e.preventDefault();
        jpmNavigate(this.href);
    });
    $(document).off("submit.jpmFormNav", "#jpm-main-content form").on("submit.jpmFormNav", "#jpm-main-content form", function (e) {
        var $form = $(this);
        if ($form.attr("id") === "jpmForm") {
            return;
        }
        if (($form.attr("enctype") || "").toLowerCase() === "multipart/form-data") {
            return;
        }
        if ($form.attr("target")) {
            return;
        }
        e.preventDefault();
        jpmSubmitNavigationForm($form);
    });
    $(window).off("popstate.jpmNav").on("popstate.jpmNav", function () {
        jpmNavigate(window.location.href, {push: false});
    });
    if (!window.history.state || !window.history.state.url) {
        window.history.replaceState({url: window.location.href}, "", window.location.href);
    }
    jpmShellInitialized = true;
}

function renderPartialPage(html, url, options) {
    var parser = new DOMParser();
    var doc = parser.parseFromString(html, "text/html");
    var resolvedUrl = resolveRenderedPageUrl(doc, url);
    var nextContent = doc.querySelector("#jpm-main-content");
    if (!nextContent) {
        window.location = resolvedUrl;
        return;
    }
    var currentContent = document.querySelector("#jpm-main-content");
    if (!currentContent) {
        window.location = resolvedUrl;
        return;
    }
    $(".jpm-menu-item").removeClass("active");
    currentContent.innerHTML = nextContent.innerHTML;
    normalizeBodyOverlayState();
    document.title = doc.title || document.title;
    executeBodyScripts(doc);
    if (options && options.push === false) {
        history.replaceState({url: resolvedUrl}, "", resolvedUrl);
    } else if (!options || options.replace !== true) {
        history.pushState({url: resolvedUrl}, "", resolvedUrl);
    } else {
        history.replaceState({url: resolvedUrl}, "", resolvedUrl);
    }
    normalizeBodyOverlayState();
    initPage();
}

function jpmNavigate(url, options) {
    if (jpmNavigator.loading) {
        return;
    }
    jpmNavigator.loading = true;
    closeTransientUi();
    jpmBlock();
    $.ajax({
        url: normalizeUrl(url),
        type: "GET",
        cache: false,
        headers: {
            "X-Requested-With": "XMLHttpRequest",
            "X-JPM-NAVIGATION": "partial"
        },
        success: function (html, textStatus, xhr) {
            // Immediate operations answer with a JPMPostResponse (JSON) instead of
            // a redirect, so we never fall back to a full-page GET that would re-run
            // the operation.
            var contentType = xhr.getResponseHeader("Content-Type") || "";
            if (contentType.indexOf("application/json") >= 0) {
                // Show the standard confirmation dialog (the "cartel"). For the
                // success+navigate case, flag handoff so the block overlay is kept
                // while the dialog is shown (hidden behind it), removing the
                // interactive gap where a double click could fire a second
                // navigation and drop this one.
                if (html && html.ok && html.next && html.next !== "-" && html.next !== "EXECUTOR_RELOAD" && !html.confirmation) {
                    jpmNavigator.handoff = true;
                }
                jpmSelectionSucceeded(html, url);
                processFormResponse(html);
                return;
            }
            var finalUrl = xhr.responseURL ? xhr.responseURL : normalizeUrl(url);
            renderPartialPage(html, finalUrl, options || {});
        },
        error: function () {
            window.location = url;
        },
        complete: function () {
            normalizeBodyOverlayState();
            if (jpmNavigator.handoff) {
                // The success dialog is shown and will navigate when it auto-closes:
                // free the loading flag so that follow-up navigation can start, but
                // keep the block overlay (hidden behind the dialog) so the page
                // stays non-clickable meanwhile — no gap for a double click.
                jpmNavigator.handoff = false;
                jpmNavigator.loading = false;
            } else {
                jpmNavigator.loading = false;
                jpmUnBlock();
            }
        }
    });
}

function jpmSubmitNavigationForm($form) {
    var method = ($form.attr("method") || "GET").toUpperCase();
    jpmNavigator.loading = true;
    closeTransientUi();
    jpmBlock();
    var serializedData = $form.serialize();
    var requestUrl = $form.attr("action") || window.location.href;
    var requestData = serializedData;
    if (method === "GET") {
        // Mirror native GET form semantics: the form fields REPLACE the whole
        // query string. If we let jQuery append serialized data to the current
        // URL (which already carries page/_ls/... from prior navigation), the
        // params accumulate (e.g. ?page=4&_ls=1&page=20&_ls=1...) and the server
        // binds the wrong (duplicated) page. Build the query from the form alone.
        var base = new URL(requestUrl, window.location.href);
        base.search = "";
        requestUrl = base.toString() + (serializedData ? "?" + serializedData : "");
        requestData = undefined;
    }
    $.ajax({
        url: requestUrl,
        type: method,
        data: requestData,
        cache: method === "GET" ? false : undefined,
        headers: {
            "X-Requested-With": "XMLHttpRequest",
            "X-JPM-NAVIGATION": "partial"
        },
        success: function (html, textStatus, xhr) {
            var finalUrl = xhr.responseURL ? xhr.responseURL : normalizeUrl(requestUrl);
            renderPartialPage(html, finalUrl, {replace: false});
        },
        error: function () {
            HTMLFormElement.prototype.submit.call($form[0]);
        },
        complete: function () {
            jpmNavigator.loading = false;
            normalizeBodyOverlayState();
            jpmUnBlock();
        }
    });
}

// IDs only; sessionStorage keeps selections isolated by tab, user and list context.
var jpmSelectionMemory = Object.create(null);
function jpmSelectionRead(key) {
    if (Object.prototype.hasOwnProperty.call(jpmSelectionMemory, key)) {
        return jpmSelectionMemory[key].slice();
    }
    try {
        var ids = JSON.parse(sessionStorage.getItem(key) || '[]');
        return Array.isArray(ids) ? Array.from(new Set(ids.filter(function (id) {
            return typeof id === 'string' && id.length > 0;
        }))) : [];
    } catch (e) {
        return jpmSelectionMemory[key] || [];
    }
}
function jpmSelectionWrite(key, ids) {
    jpmSelectionMemory[key] = ids.slice();
    try {
        // Keep an empty snapshot so browser Back cannot resurrect an old review.
        sessionStorage.setItem(key, JSON.stringify(ids));
    } catch (e) {
        // Keep selection working for partial navigation if storage is disabled.
    }
}
function jpmSelectionKey(table) {
    return 'jpm.selection:' + JSON.stringify([getContextPath(), currentUser,
        table.attr('data-selection-entity'), table.attr('data-selection-owner') || '',
        table.attr('data-selection-owner-id') || '']);
}
function jpmSelectionSucceeded(data, url) {
    if (!data || !data.ok) {
        return;
    }
    var source = new URL(url, window.location.href);
    var current = new URL(window.location.href);
    var key = source.searchParams.get('_jpmSelectionKey');
    if (!key && source.pathname === current.pathname) {
        key = current.searchParams.get('_jpmSelectionKey');
    }
    if (key && key.startsWith('jpm.selection:')) {
        jpmSelectionWrite(key, []);
    }
}
function jpmSelectionReviewLink(button, table) {
    var key = jpmSelectionKey(table);
    var ids = jpmSelectionRead(key);
    if (!ids.length) {
        return;
    }
    var url = new URL(button.attr('href').replace('@@', ids.map(encodeURIComponent).join(',')), window.location.href);
    url.searchParams.set('selectionReview', 'true');
    url.searchParams.set('_jpmSelectionKey', key);
    url.searchParams.set('_jpmSelectionReturn', window.location.href);
    jpmNavigate(url.href);
}
function initPersistentSelection() {
    $('.jpm-list-table[data-selection-entity]').each(function () {
        var table = $(this);
        var button = table.find('.selected-operation[data-selection-mode="persistent"]').first();
        if (!button.length) {
            return;
        }
        var key = jpmSelectionKey(table);
        function refresh() {
            var ids = jpmSelectionRead(key);
            table.find('.selectable').each(function () {
                $(this).prop('checked', ids.includes($(this).attr('data-id')));
            });
            var checks = table.find('.selectable');
            var checked = checks.filter(':checked').length;
            table.find('#select_unselect_all').prop('checked', checks.length > 0 && checked === checks.length)
                    .prop('indeterminate', checked > 0 && checked < checks.length);
            table.find('.jpm-selection-count').text(ids.length);
        }
        table.find('.jpm-selection-toolbar').prop('hidden', false);
        table.find('.selectable').off('change.jpmSelection').on('change.jpmSelection', function () {
            var ids = jpmSelectionRead(key);
            var id = $(this).attr('data-id');
            if (this.checked && !ids.includes(id)) {
                ids.push(id);
            } else if (!this.checked) {
                ids = ids.filter(function (selected) { return selected !== id; });
            }
            jpmSelectionWrite(key, ids);
            // Don't restore other checkboxes while select-all is updating them.
            table.find('.jpm-selection-count').text(ids.length);
            var checks = table.find('.selectable');
            var checked = checks.filter(':checked').length;
            table.find('#select_unselect_all').prop('checked', checks.length > 0 && checked === checks.length)
                    .prop('indeterminate', checked > 0 && checked < checks.length);
        });
        table.find('.jpm-selection-clear').off('click.jpmSelection').on('click.jpmSelection', function () {
            jpmSelectionWrite(key, []);
            refresh();
        });
        table.find('.jpm-selection-review').off('click.jpmSelection').on('click.jpmSelection', function () {
            jpmSelectionReviewLink(button, table);
        });
        refresh();
    });
    var review = $('#jpm-selection-review');
    if (!review.length) {
        return;
    }
    var params = new URL(window.location.href).searchParams;
    var key = params.get('_jpmSelectionKey');
    // Direct links also work, but never mutate an unrelated stored selection.
    var validKey = key && key.startsWith('jpm.selection:');
    var hasSnapshot = validKey && Object.prototype.hasOwnProperty.call(jpmSelectionMemory, key);
    try {
        hasSnapshot = hasSnapshot || (validKey && sessionStorage.getItem(key) !== null);
    } catch (e) {
        // A direct link still works when browser storage is disabled.
    }
    if (hasSnapshot) {
        var snapshot = jpmSelectionRead(key);
        review.find('tr[data-selection-id]').each(function () {
            if (!snapshot.includes($(this).attr('data-selection-id'))) {
                $(this).remove();
            }
        });
    }
    function remainingIds() {
        return review.find('tr[data-selection-id]').map(function () {
            return $(this).attr('data-selection-id');
        }).get();
    }
    function updateReview() {
        var ids = remainingIds();
        if (validKey) {
            jpmSelectionWrite(key, ids);
        }
        review.find('.jpm-selection-count').text(ids.length);
        review.find('.jpm-selection-continue').prop('disabled', !ids.length || review.find('[data-unavailable="true"]').length > 0);
    }
    review.find('.jpm-selection-remove').off('click.jpmSelection').on('click.jpmSelection', function () {
        $(this).closest('tr').remove();
        updateReview();
    });
    review.find('.jpm-selection-cancel').off('click.jpmSelection').on('click.jpmSelection', function () {
        var returnUrl = params.get('_jpmSelectionReturn');
        if (returnUrl && new URL(returnUrl, window.location.href).origin === window.location.origin) {
            jpmNavigate(returnUrl);
        } else {
            window.history.back();
        }
    });
    review.find('.jpm-selection-continue').off('click.jpmSelection').on('click.jpmSelection', function () {
        var ids = remainingIds();
        if (!ids.length || review.find('[data-unavailable="true"]').length) {
            return;
        }
        var url = new URL(window.location.href);
        var parts = url.pathname.split('/');
        parts[parts.length - 2] = ids.map(encodeURIComponent).join(',');
        url.pathname = parts.join('/');
        url.searchParams.delete('selectionReview');
        url.searchParams.delete('_jpmSelectionReturn');
        if (review.attr('data-confirm') === 'true') {
            // The review itself is the confirmation for direct POST operations.
            var form = $('<form id="jpmForm" method="POST" style="display:none"></form>').attr('action', url.href);
            $('#jpmForm').remove();
            $('body').append(form);
            buildAjaxJpmFormObject(form, function (data) {
                if (data.ok) {
                    form.remove();
                }
                processFormResponse(data);
            }).submit();
        } else {
            jpmNavigate(url.href);
        }
    });
    updateReview();
}

var initPage = function () {
    try {
        initShell();
        initPersistentSelection();
        //Clean empty help-blocks
        $(".help-block:empty").remove();
        $(".card-body:not(:has(*))").parent(".card").parent().remove();
        $(".row-fluid:not(:has(div))").remove();
        $(".sortable").off("click.jpmSort").on("click.jpmSort", function () {
            var currentHeader = $(this);
            var nextDirection = "ASC";
            if (currentHeader.hasClass("sorted")) {
                if (currentHeader.find(".sort-icon").hasClass("fa-sort-alpha-down")) {
                    nextDirection = "DESC";
                } else {
                    nextDirection = "ASC";
                }
            }
            var nextUrl = $(this).attr("data-cp") + $(this).attr("data-entity") + "/sort?fieldId=" + $(this).attr("data-field") + "&direction=" + nextDirection;
            jpmNavigate(nextUrl);
        });

        // === Tooltips === //
        //TODO repleace with something lighter
        $('.tip').tooltip();
        $('.tip-left').tooltip({placement: 'left'});
        $('.tip-right').tooltip({placement: 'right'});
        $('.tip-top').tooltip({placement: 'top'});
        $('.tip-bottom').tooltip({placement: 'bottom'});

        $("#search-menu").off("keyup.jpmSearch").on("keyup.jpmSearch", function (e) {
            let value = e.target.value;
            var normalizedValue = value.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '');
            $("#searchDropdown .dropdown-menu").remove();
            $("#searchDropdown").append('<ul class="dropdown-menu"></ul>');
            if (value.length >= 2) {
                let empty = true;
                $(".jpm-menu-item").each(function () {
                    if ($(this).last().text().toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').includes(normalizedValue)) {
                        let html = '<li><a class="dropdown-item" href="' + $(this).attr("href") + '">' + $(this).html() + '</a></li>';
                        $("#searchDropdown .dropdown-menu").append(html);
                        empty = false;
                    }
                });
                if (empty) {
                    $("#searchDropdown .dropdown-menu").append('<li><a class="dropdown-item disabled" href="javascript:;"><span class="fa fa-eye-slash"></span></a></li>');
                }
                $("#searchDropdown .dropdown-menu").toggle();
            }
        });
        $("#search-menu").off("input.jpmSearchCleanup").on("input.jpmSearchCleanup", function () {
            if (!$(this).val()) {
                $("#searchDropdown .dropdown-menu").remove();
            }
        });
        $("#search-menu").off("keydown.jpmSearchCleanup").on("keydown.jpmSearchCleanup", function (e) {
            if (e.key === "Escape") {
                $("#searchDropdown .dropdown-menu").remove();
                $(this).val("").blur();
            }
        });
        refreshFavoriteMenu();
        refreshRecentMenu();

        $(document).off("click.jpmInlineBoolean", ".inline-boolean").on("click.jpmInlineBoolean", ".inline-boolean", function () {
            var instanceId = $(this).attr("data-id");
            var field = $(this).attr("data-field-name");
            var entity = $(this).attr("data-entity-id");
            var i = $(this).find("span");
            var icon = i.attr("class");
            var iconT = $(this).attr("data-true-icon");
            var iconF = $(this).attr("data-false-icon");
            $.ajax({
                url: getContextPath() + "jpm/" + entity + "/" + instanceId + "/iledit?name=" + field + "&value=" + ((icon === iconT) ? "" : "1"),
                type: "POST",
                success: function () {
                    if (icon === iconT) {
                        i.removeClass(iconT).addClass(iconF);
                    } else {
                        i.removeClass(iconF).addClass(iconT);
                    }
                }
            });
        });

        $(".inline-edit-combo").each(function () {
            $(this).editable(getContextPath() + 'jpm/' + $(this).attr("data-contextualEntity") + '/' + $(this).attr("data-instanceId") + '/iledit?name=' + $(this).attr("data-name"), {
                placeholder: "-",
                type: "select",
                //tooltip: 'Modificar', //TODO
                cssclass: 'inline-select',
                data: $(this).attr("data-options")
            });
        });
        $("a").each(function () {
            if ($(this).attr("href")) {
                $(this).attr("href", $(this).attr("href").replace("@cp@/", getContextPath()));
            }
        });

        $(".selected-operation").off("click.jpmSelectedOperation").on("click.jpmSelectedOperation", function (e) {
            e.preventDefault();
            var table = $(this).closest('.jpm-list-table');
            if ($(this).attr('data-selection-mode') === 'persistent') {
                jpmSelectionReviewLink($(this), table);
                return;
            }
            var instanceIds = $.map(table.find('.selectable:checked'), function (n, i) {
                return $(n).attr("data-id");
            }).join(',');
            if (instanceIds !== "") {
                var btn = $(this);
                var confirm = btn.hasClass("confirm-true");
                var $href = $(this).attr("href").replace("@@", instanceIds);
                if (confirm) {
                    jpmDialogConfirm({
                        callback: function () {
                            jpmBlock();
                            $("#tmpjpmForm").remove();
                            var form = $('<form method="POST" action="' + $href + '" id="tmpjpmForm" style="display:none"></form>');
                            $("body").append(form);
                            buildAjaxJpmFormObject(form, function (data) {
                                processFormResponse(data);
                            }).submit();
                            return true;
                        }
                    });
                } else {
                    jpmBlock();
                    jpmNavigate($href);
                }
            }
        });

        if ($.fn.select2) {
            $("<script type=text/javascript' src='" + getContextPath() + "static/js/locale/select2/" + localeLanguage + ".js'></script>").appendTo("head");
            $("<link href='" + getContextPath() + "static/css/select2.css' rel='stylesheet'>").appendTo("head");
            jQuery.fn.extend({
                disableSelect2: function () {
                    return this.each(function () {
                        select = $(this);
                        var n = select.attr("name");
                        select.select2("enable", false);
                        select.parents("form").append("<input type='hidden' name='" + n + "' id='select2Disabled_" + n + "' value='" + select.val() + "'/>");
                    });
                },
                enableSelect2: function () {
                    return this.each(function () {
                        select = $(this);
                        var n = select.attr("name");
                        select.select2("enable", true);
                        $("#select2Disabled_" + n).remove();
                    });
                },
                /*
                 How to use (those are the defaults) : 
                 
                 $("#select2ID").buildJpmSelect2({
                 entity: "<REQUIRED>",
                 field: "<REQUIRED>",
                 textField: "<REQUIRED>",
                 placeholder: "...",
                 minSearch: 0,
                 filter: "",
                 ownerId: "",
                 related: null, (use another select2 object here)
                 sortBy: "",
                 pageSize: 10
                 });
                 */
                buildJpmSelect2: function (params) {
                    return this.each(function () {
                        select = $(this);
                        var s2 = select.select2({
                            placeholder: params.placeHolder || "...",
                            allowClear: true,
                            width: 'resolve',
                            dropdownCssClass: "bigdrop",
                            minimumInputLength: params.minSearch || 0,
                            ajax: {
                                url: getContextPath() + "jpm/" + params.entity + ".json",
                                dataType: 'json',
                                processResults: function (data, params) {
                                    params.page = params.page || 1;
                                    return {
                                        results: data.results,
                                        pagination: {
                                            more: data.more
                                        }
                                    };
                                },
                                data: function (p) {
                                    return {
                                        owner: (params.owner) ? params.owner : "",
                                        ownerId: (params.ownerId) ? params.ownerId : "",
                                        filter: (params.filter) ? params.filter : "",
                                        currentId: params.currentId || "",
                                        relatedValue: params.related
                                                ? Array.isArray(params.related)
                                                ? params.related.map(function (sel) {
                                                    return sel.val();
                                                }).join(',')
                                                : params.related.val()
                                                : "",
                                        textField: params.textField || "",
                                        query: p.term,
                                        sortBy: params.sortBy || "",
                                        pageSize: params.pageSize || 10,
                                        page: p.page
                                    };
                                }
                            }
                        });
                        //All related must be reseted
                        s2.on("change", function () {
                            select.parents(".jpm-content-panels:first").find("select[data-related='" + params.field + "']").val(null).trigger("change");
                        });
                    });
                }
            });
        }

        initFunctions();
    } finally {
        $("#loading-div").fadeOut();
    }
};

function jpmBlock() {
    $.blockUI({
        css: {
            border: 'none',
            padding: '15px',
            backgroundColor: 'none',
            opacity: .6
        },
        overlayCSS: {
            backgroundColor: '#000',
            opacity: .6
        },
        message: '<img style="width: 150px; height: 150px;" src="' + getContextPath() + 'static/img/main_loading.gif" />'
    });
}

let jpmUnBlock = function () {
    $.unblockUI();
};

var processFormResponse = function (data) {
    $("#jpm_confirm").remove();
    if (data.ok) {
        if (data.messages.length > 0) {
            var $message = '<ul>';
            $.each(data.messages, function (m, text) {
                $message += "<li>" + text.text + "</li>";
            });
            $message += "</ul>";
            let params = {
                title: messages["jpm.modal.confirm.close"],
                titleBackground: 'bg-success text-light',
                message: $message
            };
            if (!data.next || data.next === "" || data.next === "-") {
                jpmUnBlock();
            } else if (data.next === "EXECUTOR_RELOAD") {
                params.closeTimeout = data.messageDelay;
                params.callback = function () {
                    jpmNavigate(window.location.href, {push: false, replace: true});
                };
            } else {
                params.closeTimeout = data.messageDelay;
                params.callback = function () {
                    jpmNavigate(getContextPath() + (data.next.startsWith("/") ? data.next.substr(1) : data.next));
                };
            }
            jpmDialog(params);
        } else {
            // Success without messages: go on directly (otherwise the page stays blocked).
            // Deferred so the current navigation finishes and frees jpmNavigator.loading first.
            if (!data.next || data.next === "" || data.next === "-") {
                jpmUnBlock();
            } else if (data.next === "EXECUTOR_RELOAD") {
                setTimeout(function () {
                    jpmNavigate(window.location.href, {push: false, replace: true});
                }, 0);
            } else {
                setTimeout(function () {
                    jpmNavigate(getContextPath() + (data.next.startsWith("/") ? data.next.substr(1) : data.next));
                }, 0);
            }
        }
    } else {
        $(".form-control").removeClass("is-invalid");
        $(".jpm-validator-text").remove();
        if (data.confirmation) {
            jpmDialogConfirm({
                message: data.confirmation.text,
                callback: function () {
                    var form = $('#jpmForm');
                    if (form.length === 0) {
                        form = $('#tmpjpmForm');
                    }
                    form.append("<input type='hidden' name='jpm_confirm' value='true' id='jpm_confirm' />");
                    var extraInputs = $("<div style='display: none;'></div>");
                    $(".jpm-dialog-confirm").find("input,select,textarea").each(function () {
                        extraInputs.append($(this));
                    });
                    form.append(extraInputs);
                    form.submit();
                    return true;
                }
            });
        }
        //Entity
        if (data.messages.length > 0) {
            var $message = '<div><ul>';
            $.each(data.messages, function (m, text) {
                $message += "<li>" + text.text + "</li>";
            });
            $message = $message + "</ul></div>";
            jpmDialog({
                title: "",
                message: $message,
                titleBackground: 'bg-danger text-light',
                okBtn: messages["jpm.modal.confirm.close"],
                callback: jpmUnBlock
            });
        }
        //field
        $.each(data.fieldMessages, function (fieldId, msgs) {
            var controlGroup = $("#control-group-" + fieldId);
            controlGroup.addClass("has-error");
            $.each(msgs, function (i, item) {
                controlGroup.find(".form-control").addClass('is-invalid');
                controlGroup.find(".form-select").addClass('is-invalid');
                controlGroup.find(".converted-field-container").append('<div class="invalid-feedback jpm-validator-text">' + item.text + '</div>');
            });
        });
        jpmUnBlock();
    }
};

function buildAjaxJpmForm(formId, callback, beforeSubmit, beforeSerialize) {
    if (!formId) {
        formId = "jpmForm";
    }
    return buildAjaxJpmFormObject($('#' + formId), callback, beforeSubmit, beforeSerialize);
}

function buildAjaxJpmFormObject(form, callback, beforeSubmit, beforeSerialize) {
    return form.ajaxForm({
        dataType: 'json',
        beforeSerialize: function ($form, options) {
            if (beforeSerialize) {
                if (!beforeSerialize($form, options)) {
                    return false;
                }
            }
        },
        beforeSubmit: function (arr, $form, options) {
            if (beforeSubmit) {
                if (!beforeSubmit(arr, $form, options)) {
                    return false;
                }
            }
            jpmBlock();
        },
        success: function (data) {
            jpmSelectionSucceeded(data, form.attr('action') || window.location.href);
            if (callback) {
                try {
                    callback(data);
                } finally {
                    jpmUnBlock();
                }
            } else {
                processFormResponse(data);
            }
        },
        error: function (data) {
            console.log(data);
            jpmDialog({
                title: "",
                message: "Unexpected error!",
                titleBackground: 'bg-danger text-light',
                okBtn: messages["jpm.modal.confirm.close"],
                callback: jpmUnBlock
            });
        }
    });
}

function setEntityVal(select, id, callback) {
    $.getJSON(getContextPath() + "jpm/" + select.attr('data-entity') + "/" + id + ".json", {
        textField: ((!!select.attr('data-textField')) ? select.attr('data-textField') : "")
    }, function (data) {
        select.append($("<option>").val(id).text(data.text));
        select.val(id).trigger("change");
        if (callback) {
            callback(select, data);
        }
    });
    return select;
}

/**
 * Single websocket (STOMP over SockJS) client shared by every page: pages are
 * loaded with partial navigation, so connecting on each page would leave one
 * open connection (and duplicated subscriptions) per visited page.
 */
var jpmAsyncWs = {client: null, connecting: false, queue: [], subscriptions: [], page: 0};

function jpmAsyncWsScripts(callback) {
    if (window.SockJS && window.Stomp) {
        callback();
        return;
    }
    var failed = function () {
        // The scripts could not be loaded: let a later page try again
        jpmAsyncWs.connecting = false;
        jpmAsyncWs.queue = [];
    };
    $.getScript(getContextPath() + "static/js/sockjs.min.js", function () {
        $.getScript(getContextPath() + "static/js/stomp.min.js", callback).fail(failed);
    }).fail(failed);
}

function jpmAsyncWsClient(callback) {
    if (jpmAsyncWs.client && jpmAsyncWs.client.connected) {
        callback(jpmAsyncWs.client);
        return;
    }
    jpmAsyncWs.queue.push(callback);
    if (jpmAsyncWs.connecting) {
        return;
    }
    jpmAsyncWs.connecting = true;
    jpmAsyncWsScripts(function () {
        var client = Stomp.over(new SockJS(getContextPath() + 'jpm-websocket'));
        client.debug = null;
        client.connect({}, function () {
            jpmAsyncWs.client = client;
            jpmAsyncWs.connecting = false;
            var pending = jpmAsyncWs.queue;
            jpmAsyncWs.queue = [];
            $.each(pending, function (i, cb) {
                cb(client);
            });
        }, function () {
            // Connection lost/refused or ERROR frame: close it (if still open) and let the next page connect again
            try {
                client.disconnect();
            } catch (e) {
            }
            jpmAsyncWs.client = null;
            jpmAsyncWs.connecting = false;
            jpmAsyncWs.queue = [];
            jpmAsyncWs.subscriptions = [];
        });
    });
}

function asynchronicOperationProgress(id) {
    // A new page: drop the subscriptions of the previous one
    var page = ++jpmAsyncWs.page;
    $.each(jpmAsyncWs.subscriptions, function (i, subscription) {
        try {
            subscription.unsubscribe();
        } catch (e) {
        }
    });
    jpmAsyncWs.subscriptions = [];
    jpmAsyncWsClient(function (stompClient) {
        if (page !== jpmAsyncWs.page) {
            return; // the user already left the page that asked for this
        }
        jpmAsyncWs.subscriptions.push(stompClient.subscribe('/asynchronicOperationExecutor/progress/' + id, function (s) {
            $(".asynchronic").addClass('disabled');
            var id = "#asynchronicProgress";
            var r = JSON.parse(s.body);
            $(id).removeClass('d-none').show();
            $(id + " > .progress-bar").css("width", (Math.round(r.percent * 100) / 100) + "%");
            $(id + "_status").text((Math.round(r.percent * 100) / 100) + "% (" + r.status + ")");
        }));
        jpmAsyncWs.subscriptions.push(stompClient.subscribe('/asynchronicOperationExecutor/done/' + id, function (s) {
            var res = JSON.parse(s.body);
            if (res.error !== null && res.error !== '') {
                jpmDialog({
                    message: res.error,
                    titleBackground: "bg-danger",
                    callback: function () {
                        window.history.back();
                    }
                });
            } else {
                var status = res.status;
                if (status !== '') {
                    jpmDialogConfirm({
                        message: status,
                        callback: function () {
                            jpmNavigate(window.location.href, {push: false, replace: true});
                        }
                    });
                    setTimeout(function () {
                        jpmNavigate(window.location.href, {push: false, replace: true});
                    }, 2000);
                }
            }
            $("#asynchronicProgress").addClass('d-none').hide();
            $(".asynchronic").removeClass('disabled');
        }));
        stompClient.send("/jpm/asynchronicOperationExecutorProgress", {}, JSON.stringify({'id': id}));
    });
}

$(document).on("click", ".viewAttachmentIco", function (e) {
    e.preventDefault();
    var ct = $(this).data("type");
    var id = $(this).data("id");
    var entity = $(this).data("entity");
    var version = $(this).attr("data-version");
    var versionQuery = version ? "&v=" + encodeURIComponent(version) : "";
    var downloadable = $(this).data("downloadable");
    var $textAndPic = $('<div id="attachmentPopup"></div>');
    var html = "";
    if (ct.includes("image")) {
        html = html + "<img id='attachmentImg' src='" + getContextPath() + "static/" + entity + "/" + id + "/downloadAttachment?download=false" + versionQuery + "'/>";
    } else if (ct.includes("pdf")) {
        html = html + "<iframe src='" + getContextPath() + "static/" + entity + "/" + id + "/downloadAttachment?download=false" + versionQuery + "' style='height:500px;width:100%;'></iframe>";
    } else {
        html = html + "<div class='alert alert-info' >" + messages["jpm.modal.attachment.preview"] + "</div>";
    }
    $textAndPic.append(html);
    if (downloadable) {
        jpmDialogConfirm({
            title: messages["jpm.modal.attachment.title"],
            okBtn: messages["jpm.modal.attachment.download"],
            message: $textAndPic.html(),
            addClass: "modal-lg",
            callback: function () {
                document.location = getContextPath() + "static/" + entity + "/" + id + "/downloadAttachment?download=true" + versionQuery;
            }
        });
    } else {
        jpmDialog({
            title: messages["jpm.modal.attachment.title"],
            message: $textAndPic.html(),
            addClass: "modal-lg"
        });
    }
});
$(window).on("load", initPage);
