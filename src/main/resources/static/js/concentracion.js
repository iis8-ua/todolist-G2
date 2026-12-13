(function () {
    var tarjeta = document.querySelector('.concentracion-card');
    if (!tarjeta) {
        return;
    }

    var tareaId = tarjeta.getAttribute('data-tarea-id');
    var duracionEstimadaMinutos = parseInt(tarjeta.getAttribute('data-duracion-minutos'), 10) || 25;
    var minutosTrabajo = parseInt(tarjeta.getAttribute('data-minutos-trabajo'), 10) || 25;
    var minutosDescanso = parseInt(tarjeta.getAttribute('data-minutos-descanso'), 10) || 5;
    var minutosDescansoLargo = parseInt(tarjeta.getAttribute('data-minutos-descanso-largo'), 10) || 15;
    var pomodorosLargo = parseInt(tarjeta.getAttribute('data-pomodoros-largo'), 10) || 4;
    var clave = 'concentracion_tarea_' + tareaId;

    var parametros = new URLSearchParams(window.location.search);
    if (parametros.get('nueva') === '1') {
        localStorage.removeItem(clave);
        if (window.history && window.history.replaceState) {
            window.history.replaceState({}, '', window.location.pathname);
        }
    }

    var display = document.getElementById('temporizador');
    var estadoTexto = document.getElementById('estadoTemporizador');
    var faseTexto = document.getElementById('faseTemporizador');
    var cicloTexto = document.getElementById('cicloActual');
    var completadosTexto = document.getElementById('pomodorosCompletados');
    var aviso = document.getElementById('avisoFin');
    var btnIniciar = document.getElementById('btnIniciar');
    var btnPausar = document.getElementById('btnPausar');
    var btnReanudar = document.getElementById('btnReanudar');
    var btnFinalizar = document.getElementById('btnFinalizar');
    var radiosModo = document.querySelectorAll('input[name="modo"]');

    var intervalo = null;
    var guardando = false;
    var finalizando = false;
    var avisoTimer = null;
    var estado = cargarEstado();

    marcarModo(estado.modo);

    function modoSeleccionado() {
        for (var i = 0; i < radiosModo.length; i++) {
            if (radiosModo[i].checked) {
                return radiosModo[i].value;
            }
        }
        return 'ESTIMADO';
    }

    function marcarModo(modo) {
        for (var i = 0; i < radiosModo.length; i++) {
            radiosModo[i].checked = radiosModo[i].value === modo;
        }
    }

    function duracionInicialSegundos(modo) {
        return (modo === 'POMODORO' ? minutosTrabajo : duracionEstimadaMinutos) * 60;
    }

    function nuevoEstado() {
        var modo = modoSeleccionado();
        return {
            tareaId: tareaId,
            modo: modo,
            estado: 'inicial',
            fase: 'TRABAJO',
            duracionFaseSegundos: duracionInicialSegundos(modo),
            faseAcumuladoMs: 0,
            faseReanudadoEn: null,
            inicioFase: null,
            pomodorosCompletados: 0
        };
    }

    function cargarEstado() {
        var guardado = localStorage.getItem(clave);
        if (!guardado) {
            return nuevoEstado();
        }
        try {
            var datos = JSON.parse(guardado);
            if (String(datos.tareaId) !== String(tareaId) || !datos.modo || !datos.fase) {
                return nuevoEstado();
            }
            if (!datos.duracionFaseSegundos) {
                datos.duracionFaseSegundos = duracionInicialSegundos(datos.modo);
            }
            if (datos.faseAcumuladoMs == null) {
                datos.faseAcumuladoMs = 0;
            }
            if (datos.pomodorosCompletados == null) {
                datos.pomodorosCompletados = 0;
            }
            return datos;
        } catch (e) {
            return nuevoEstado();
        }
    }

    function guardar() {
        localStorage.setItem(clave, JSON.stringify(estado));
    }

    function trabajadoFaseMs() {
        var ms = estado.faseAcumuladoMs || 0;
        if (estado.estado === 'en_marcha' && estado.faseReanudadoEn) {
            ms += Date.now() - estado.faseReanudadoEn;
        }
        return Math.min(ms, estado.duracionFaseSegundos * 1000);
    }

    function restanteFase() {
        return Math.max(0, estado.duracionFaseSegundos - Math.floor(trabajadoFaseMs() / 1000));
    }

    function formatear(segundos) {
        var horas = Math.floor(segundos / 3600);
        var minutos = Math.floor((segundos % 3600) / 60);
        var seg = segundos % 60;
        var mm = String(minutos).padStart(2, '0');
        var ss = String(seg).padStart(2, '0');
        return horas > 0 ? horas + ':' + mm + ':' + ss : mm + ':' + ss;
    }

    function etiquetaFase() {
        if (estado.modo === 'ESTIMADO') {
            return 'Tiempo estimado';
        }
        if (estado.fase === 'DESCANSO') {
            return 'Descanso';
        }
        if (estado.fase === 'DESCANSO_LARGO') {
            return 'Descanso largo';
        }
        return 'Trabajo';
    }

    function pintarCiclo() {
        faseTexto.textContent = etiquetaFase();

        if (estado.modo === 'POMODORO') {
            var ciclo = (estado.pomodorosCompletados % pomodorosLargo) + 1;
            cicloTexto.textContent = 'Ciclo ' + ciclo + ' de ' + pomodorosLargo;
            completadosTexto.textContent = estado.pomodorosCompletados + ' pomodoros completados';
        } else {
            cicloTexto.textContent = 'Ciclo 1';
            completadosTexto.textContent = '0 pomodoros completados';
        }
    }

    function pintar() {
        display.textContent = formatear(restanteFase());
        pintarCiclo();

        if (estado.estado === 'inicial') {
            estadoTexto.textContent = 'Listo para empezar';
        } else if (estado.estado === 'en_marcha') {
            estadoTexto.textContent = 'En marcha';
        } else if (estado.estado === 'pausado') {
            estadoTexto.textContent = 'En pausa';
        } else {
            estadoTexto.textContent = 'Tiempo terminado';
        }

        btnIniciar.disabled = estado.estado !== 'inicial';
        btnPausar.disabled = estado.estado !== 'en_marcha';
        btnReanudar.disabled = estado.estado !== 'pausado';
        btnFinalizar.disabled = estado.estado === 'inicial';

        for (var i = 0; i < radiosModo.length; i++) {
            radiosModo[i].disabled = estado.estado !== 'inicial';
        }

        if (estado.estado === 'terminado') {
            aviso.style.display = 'block';
        }
    }

    function mostrarAviso(mensaje) {
        aviso.textContent = mensaje;
        aviso.style.display = 'block';
        if (avisoTimer) {
            clearTimeout(avisoTimer);
        }
        avisoTimer = setTimeout(function () {
            if (estado.estado !== 'terminado') {
                aviso.style.display = 'none';
            }
        }, 5000);
        alert(mensaje);
    }

    function pararIntervalo() {
        if (intervalo) {
            clearInterval(intervalo);
            intervalo = null;
        }
    }

    function arrancarIntervalo() {
        pararIntervalo();
        intervalo = setInterval(function () {
            if (estado.estado === 'en_marcha' && restanteFase() <= 0) {
                siguienteFase();
            } else {
                pintar();
            }
        }, 1000);
    }

    function formatearFechaLocal(ts) {
        var d = new Date(ts);
        var pad = function (n) {
            return String(n).padStart(2, '0');
        };
        return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate())
            + 'T' + pad(d.getHours()) + ':' + pad(d.getMinutes());
    }

    function postSesion(inicio, fin, minutos, tipo, finalizarSesion) {
        var cuerpo = new URLSearchParams();
        cuerpo.append('inicio', inicio);
        cuerpo.append('fin', fin);
        cuerpo.append('tipo', tipo);
        cuerpo.append('duracionMinutos', String(minutos));
        if (finalizarSesion) {
            cuerpo.append('finalizar', 'true');
        }

        return fetch('/tareas/' + tareaId + '/sesiones', {
            method: 'POST',
            headers: {'Content-Type': 'application/x-www-form-urlencoded'},
            body: cuerpo
        });
    }

    function siguienteFase() {
        pararIntervalo();

        if (estado.modo === 'ESTIMADO') {
            estado.estado = 'terminado';
            estado.faseAcumuladoMs = trabajadoFaseMs();
            estado.faseReanudadoEn = null;
            guardar();
            pintar();
            mostrarAviso('¡Tiempo terminado!');
            return;
        }

        var mensaje;
        if (estado.fase === 'TRABAJO') {
            var inicio = formatearFechaLocal(estado.inicioFase || Date.now());
            var fin = formatearFechaLocal(Date.now());
            var minutos = Math.max(1, Math.round(trabajadoFaseMs() / 60000));
            postSesion(inicio, fin, minutos, 'POMODORO', false);
            estado.pomodorosCompletados += 1;

            if (estado.pomodorosCompletados % pomodorosLargo === 0) {
                estado.fase = 'DESCANSO_LARGO';
                estado.duracionFaseSegundos = minutosDescansoLargo * 60;
                mensaje = '¡Descanso largo! Has completado ' + estado.pomodorosCompletados + ' pomodoros.';
            } else {
                estado.fase = 'DESCANSO';
                estado.duracionFaseSegundos = minutosDescanso * 60;
                mensaje = '¡Descanso!';
            }
        } else {
            estado.fase = 'TRABAJO';
            estado.duracionFaseSegundos = minutosTrabajo * 60;
            mensaje = '¡A trabajar!';
        }

        estado.estado = 'en_marcha';
        estado.faseAcumuladoMs = 0;
        estado.faseReanudadoEn = Date.now();
        estado.inicioFase = Date.now();
        guardar();
        pintar();
        arrancarIntervalo();
        mostrarAviso(mensaje);
    }

    function iniciar() {
        if (estado.estado !== 'inicial') {
            return;
        }
        var modo = modoSeleccionado();
        estado = {
            tareaId: tareaId,
            modo: modo,
            estado: 'en_marcha',
            fase: 'TRABAJO',
            duracionFaseSegundos: duracionInicialSegundos(modo),
            faseAcumuladoMs: 0,
            faseReanudadoEn: Date.now(),
            inicioFase: Date.now(),
            pomodorosCompletados: 0
        };
        guardar();
        pintar();
        arrancarIntervalo();
    }

    function pausar() {
        if (estado.estado !== 'en_marcha') {
            return;
        }
        estado.faseAcumuladoMs = trabajadoFaseMs();
        estado.faseReanudadoEn = null;
        estado.estado = 'pausado';
        pararIntervalo();
        guardar();
        pintar();
    }

    function reanudar() {
        if (estado.estado !== 'pausado') {
            return;
        }
        estado.faseReanudadoEn = Date.now();
        estado.estado = 'en_marcha';
        guardar();
        pintar();
        arrancarIntervalo();
    }

    function finalizar() {
        if (estado.estado === 'inicial' || guardando) {
            return;
        }
        guardando = true;
        finalizando = true;
        pararIntervalo();
        pintar();
        estadoTexto.textContent = 'Guardando sesión...';
        btnIniciar.disabled = true;
        btnPausar.disabled = true;
        btnReanudar.disabled = true;
        btnFinalizar.disabled = true;

        var ms = trabajadoFaseMs();
        var minutos = Math.max(1, Math.round(ms / 60000));
        var inicio = formatearFechaLocal(estado.inicioFase || Date.now());
        var fin = formatearFechaLocal(Date.now());

        if (estado.modo === 'POMODORO'
                && (estado.fase === 'DESCANSO' || estado.fase === 'DESCANSO_LARGO')) {
            fetch('/tareas/' + tareaId + '/concentracion/finalizar', {method: 'POST'})
                .then(function () {
                    localStorage.removeItem(clave);
                    window.location.href = '/tareas/' + tareaId;
                })
                .catch(function () {
                    guardando = false;
                    finalizando = false;
                    estadoTexto.textContent = 'No se pudo guardar la sesión';
                    pintar();
                    btnFinalizar.disabled = false;
                });
            return;
        }

        var tipo = estado.modo === 'POMODORO' ? 'POMODORO' : 'TIEMPO_ESTIMADO';
        postSesion(inicio, fin, minutos, tipo, true)
            .then(function () {
                localStorage.removeItem(clave);
                window.location.href = '/tareas/' + tareaId;
            })
            .catch(function () {
                guardando = false;
                finalizando = false;
                estadoTexto.textContent = 'No se pudo guardar la sesión';
                pintar();
                btnFinalizar.disabled = false;
            });
    }

    btnIniciar.addEventListener('click', iniciar);
    btnPausar.addEventListener('click', pausar);
    btnReanudar.addEventListener('click', reanudar);
    btnFinalizar.addEventListener('click', finalizar);

    for (var i = 0; i < radiosModo.length; i++) {
        radiosModo[i].addEventListener('change', function () {
            if (estado.estado !== 'inicial') {
                return;
            }
            estado.modo = modoSeleccionado();
            estado.fase = 'TRABAJO';
            estado.duracionFaseSegundos = duracionInicialSegundos(estado.modo);
            guardar();
            pintar();
        });
    }

    if (estado.estado === 'en_marcha') {
        if (restanteFase() <= 0) {
            siguienteFase();
        } else {
            arrancarIntervalo();
        }
    }
    pintar();

    function guardarAlSalir() {
        if (finalizando) {
            localStorage.removeItem(clave);
        } else {
            guardar();
        }
    }

    window.addEventListener('beforeunload', guardarAlSalir);
    window.addEventListener('pagehide', guardarAlSalir);
})();
