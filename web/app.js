const $ = id => document.getElementById(id);
const canvas = $("pond");
const ctx = canvas.getContext("2d");

const INPUT_NAMES = ["Food to the side", "Food ahead", "Food is close", "Hunger", "Always on"];
const OUTPUT_NAMES = ["Turn", "Swim"];

function send(name, value = {}){
    fetch("/command?" + new URLSearchParams({name, ...values}), { method: "POST" });
}

let pond = null;
let frames = 0;

const stream = new EventSource("/stream");
stream.onopen = () => { $("offline").hidden = true; };
stream.onerror = () => { $("offline").hidden = false; };
stream.onmessage = message => {
    pond = JSON.parse(message.data);
    requestAnimationFrame(drawPond);
    if (frames++ % 5 == 0) drawPanels();
};

$("play").onclick = () => send("play");
$("restart").onclick = () => send("restart");
$("oldest").onclick = () => send("oldest");
for (const button of document.querySelectorAll(".speed")){
    button.onclick = () => send("speed", {value: event.target.value });
}
for ( const id of ["food", "mutation" ]) {
    $(id).oninput = event => send(id, { value: event.target.value });
}
canvas.onclick = event => {
    const box = canvas.getBoundingClientRect();
    send("click", {
        x: (event.clientX - box.left) / box.width,
        y: (event.clientY - box.top) / box.height,
    });
};

function drawPond() {
    const width = Math.round(canvas.clientWidth * devicePixelRatio);
    const height = Math.round(canvas.clientHeight * devicePixelRatio);
    if (canvas.width != width || canvas.height != height) {
        canvas.width = width;
        canvas.height = height;
    }

    ctx.setTransform(width / pond.width, 0, 0, height / pond.height, 0, 0);
    ctx.clearRect(0,0, pond.width, pond.height);

    drawPlants();
    if (pond.watched) drawSightRing(pond.watched.position);
    for (const creature of pond.creatures) drawCreature(creature);
}

function circle(x,y,radius,color){
    ctx.fillStyle = color;
    ctx.beginPath();
    ctx.arc(x,y, radius, 0, Math.PI * 2);
    ctx.fill();
}

function drawPlants() {
    for (const [x, y] of pond.plants) {
        circle(x+2, y+3, 4.5, "#08383c");
        circle(x,y, 4.5, "#a9d456");
        circle(x-1.2, y-1.4, 1.8, "#e2f5a3");

    }
}

function drawSightRing([x,y,sight]){
    ctx.strokeStyle = "#ecf7f0";
    ctx.lineWidth = 2;
    ctx.setLineDash([7, 7]);
    ctx.beginPath();
    ctx.arc(x, y, sight, 0, Math.PI * 2);
    ctx.setLineDash([]);
}

function drawCreature([x, y, heading, radius, hue, speed, age]) {
    const body = 'hsl(${hue} 85% 65%)';
    const wag = Math.sin(age * 0.35) * (1 + speed * 2.5);

    ctx.save();
    ctx.translate(x +4, y+ 6);
    ctx.rotate(heading);
    ctx.scale(radius / 8, radius / 8);
    ctx.fillStyle = "rgb(4 32 36 / .4)"
    ctx.beginPath();
    ctx.ellipse(0, 0, 10, 7, 0, 0, Math.PI * 2);
    ctx.fill();
    ctx.restore();

    ctx.save();
    ctx.translate(x ,y);
    ctx.rotate(heading);
    ctx.scale(radius / 8, radius / 8);

    ctx.fillStyle = 'hsl(${hue} 70% 55%)'
    ctx.beginPath();
    ctx.moveTo(-5, -4.5);
    ctx.quadraticCurveTo(-13, wag * 0.4 - 1, -21, wag);
    ctx.quadraticCurveTo(-13, wag * 0.4 + 1, -5, 4.5);
    ctx.fill();

    ctx.fillStyle = body;
    ctx.beginPath();
    ctx.ellipse(0, 0, 10, 7, 0, 0, Math.PI * 2);
    ctx.fill();

    circle(5, -3.6, 2.7, "#fff");
    circle(5, 3.6, 2.7, "#fff");
    circle(6, -3.6, 1.4, "#10272a");
    circle(6,3.6,1.4,"#10272a");
    ctx.restore();

}

function drawPanels(){
    $("creatures").textContent = pond.creatures.length;
    $("plants").textContent = pond.plants.length;
    $("generation").textContent = pond.generation;

    $("play").textContent = pond.running ? "Pause" : "Play";
    for (const button of document.querySelectorAll(".speed")) {
        button.setAttribute("aria-pressed", Number(button.dataset.speed) == pond.speed);
    }
    showSlider("food", pond.foodGrowth, "");
    showSlider("mutation", pond.mutation, "%");

    drawChart();
    drawBody();
    if (pond.watched) drawBrain(pond.watched);
}

function showSlider(id, value, unit) {
    $(id + "Value").textContent = value + unit;
    if (!$(id).matches(":active")) $(id).value = value;
}

function drawChart() {
    const svg = $("chart");
    const width = svg.clientWidth();
    const bottom = svg.clientHeight - 8;
    const left = 46;
    const right = width - 50;
    const yFor = percent => bottom - (percent / 100) * (bottom - 12);
}

