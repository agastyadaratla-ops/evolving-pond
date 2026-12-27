const $ = id => document.getElementById(id);
const canvas = $("pond");
const ctx = canvas.getContext("2d");

const INPUT_NAMES = ["Food to the side", "Food ahead", "Food is close", "Hunger", "Always on"];
const OUTPUT_NAMES = ["Turn", "Swim"];

function send(name, values = {}){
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
    button.onclick = () => send("speed", {value: button.dataset.speed });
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
    ctx.stroke();
    ctx.setLineDash([]);
}

function drawCreature([x, y, heading, radius, hue, speed, age]) {
    const body = `hsl(${hue} 85% 65%)`;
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

    ctx.fillStyle = `hsl(${hue} 70% 55%)`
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
    const width = svg.clientWidth;
    const bottom = svg.clientHeight - 8;
    const left = 46;
    const right = width - 50;
    const yFor = percent => bottom - (percent / 100) * (bottom - 12);

    let html = [0, 50, 100].map(percent =>
        `<line class="grid" x1="${left}" x2="${right}" y1="${yFor(percent)}" y2="${yFor(percent)}"/>
     <text x="${left - 8}" y="${yFor(percent) + 4}" text-anchor="end">${percent}%</text>`
    ).join("");
      html += `<line class="luck" x1="${left}" x2="${right}" y1="${yFor(25)}" y2="${yFor(25)}"/>
     <text x="${right}" y="${yFor(25) + 20}" text-anchor="end">Pure luck</text>`;

     const scores = pond.aim;
     if (scores.length < 2){
        html += `<text x="${(left + right) / 2}" y="${yFor(70)}" text-anchor="middle">First results in a few seconds</text>`;
     }else {
        const xFor = i => left + (i / (scores.length - 1)) * (right -left);
        const last = scores[scores.length - 1];
        html += `<polyline class="score" points="${scores.map((s, i) => `${xFor(i)},${yFor(s)}`).join(" ")}"/>
     <text x="${right + 8}" y="${yFor(last) + 5}">${last}%</text>`;

     }
     svg.innerHTML = html;
}

function drawBody() {
  $("body").innerHTML = Object.entries(pond.body).map(([name, change]) => {
    const length = Math.min(50, Math.abs(change) / 2);    // a 100% change fills half the bar
    const start = change < 0 ? 50 - length : 50;
    return `<li>${name}<span class="bar"><i style="left:${start}%;width:${length}%"></i></span>
      <b>${change > 0 ? "+" : ""}${change}%</b></li>`;
  }).join("");
}

function drawBrain(creature) {
  const plural = (count, one, many) => `${count} ${count === 1 ? one : many}`;
  $("about").textContent = `Creature ${creature.id}, generation ${creature.generation}. `
    + `${plural(creature.seconds, "second", "seconds")} old, `
    + `${plural(creature.meals, "meal", "meals")}, ${plural(creature.children, "child", "children")}.`;

   const   svg = $("brain");
   const width = svg.clientWidth;
   const height = svg.clientHeight;
   const column = (count, x) => Array.from({ length: count}, (_, i) => ({ x, y: (height / count) * (i + 0.5 )}));
   const inputs = column(creature.inputs.length, 130);
   const hidden = column(creature.hidden.length, (130 + width - 60) / 2);
   const outputs = column(creature.outputs.length, width - 60);
   const color = value => value > 0 ? "var(--coral)" : "var(--glass)";
   
   let html = "";
   let w = 0;
   for (const [from, to] of [[inputs, hidden], [hidden, outputs]]) {
    for (const end of to) {
        for (const start of from) {
            const weight = creature.weights[w++];
            html += `<line x1="${start.x}" y1="${start.y}" x2="${end.x}" y2="${end.y}" stroke="${color(weight)}" stroke-width="${Math.min(6, Math.abs(weight) * 2)}" opacity=".55"/>`;
        }
    }
   }

   const dots = (spots, signals) => spots.map((spot, i) => 
    `<circle cx="${spot.x}" cy="${spot.y}" r="11" fill="#06292d"/>
     <circle cx="${spot.x}" cy="${spot.y}" r="11" fill="${color(signals[i])}"
       opacity="${Math.min(1, 0.15 + Math.abs(signals[i]))}"/>`
    ).join("");

    html += dots(inputs, creature.inputs) + dots(hidden, creature.hidden) + dots(outputs, creature.outputs);

    html += INPUT_NAMES.map((name, i) =>
    `<text x="112" y="${inputs[i].y + 5}" text-anchor="end">${name}</text>`
    ).join("");

    html += OUTPUT_NAMES.map((name, i) =>
       `<text x="${width - 42}" y="${outputs[i].y + 5}">${name}</text>`  
    ).join("");

    setInterval(() => {
        if (document.visibilityState === "visible") send("ping");
    }, 5 * 60 * 1000);

    svg.innerHTML = html;
}


