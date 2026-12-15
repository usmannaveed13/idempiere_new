package com.lesco.process.process.cm;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.adempiere.util.IProcessUI;
import org.compiere.process.ProcessInfo;
import org.compiere.util.CLogger;
import org.zkoss.util.media.Media;
import org.zkoss.zk.ui.Component;
import org.zkoss.zk.ui.Desktop;
import org.zkoss.zk.ui.Executions;
import org.zkoss.zk.ui.event.Event;
import org.zkoss.zk.ui.event.EventListener;
import org.zkoss.zk.ui.event.UploadEvent;
import org.zkoss.zul.Fileupload;

/**
 * Web replacement of the Swing dialogs of the ported MR import / export classes, for the process thread of one button run:
 * JFileChooser (open) = browser upload, JFileChooser (folder) + FileWriter = temp file offered as browser download,
 * JOptionPane.showConfirmDialog = Yes / No question. Each call waits for the user (like the modal Swing dialog), at most {@link #WAIT_MINUTES}.
 */
public final class CmWebFile {

	private static final CLogger log = CLogger.getCLogger(CmWebFile.class);
	private static final int WAIT_MINUTES = 10;
	/** CRLF: Compiere wrote the files with println on a Windows PC; the server may be another system */
	public static final String EOL = "\r\n";

	/** state of the current button run */
	private static final class Run {
		final ProcessInfo pi;
		final List<Path> temp = new ArrayList<>();

		Run(ProcessInfo pi) {
			this.pi = pi;
		}
	}

	private static final ThreadLocal<Run> RUN = new ThreadLocal<>();

	private CmWebFile() {
	}

	/** start of a button run */
	public static void begin(ProcessInfo pi) {
		RUN.set(new Run(pi));
	}

	/** end of a button run: uploaded files are deleted; files offered for download stay until the JVM ends (the browser fetches them later) */
	public static void end() {
		Run r = RUN.get();
		RUN.remove();
		if (r == null)
			return;
		for (Path p : r.temp) {
			try {
				Files.deleteIfExists(p);
				Files.deleteIfExists(p.getParent());
			} catch (IOException e) { // the ported readers do not close their streams
				p.toFile().deleteOnExit();
			}
		}
	}

	private static Run run() {
		Run r = RUN.get();
		if (r == null || r.pi.getProcessUI() == null)
			throw new AdempiereException("This button needs the web client.");
		return r;
	}

	private static Desktop desktop(Run r) {
		IProcessUI ui = r.pi.getProcessUI();
		Desktop d = ui instanceof Component ? ((Component) ui).getDesktop() : null;
		if (d == null || !d.isAlive())
			throw new AdempiereException("The browser window is closed.");
		return d;
	}

	private static void await(CountDownLatch latch) {
		try {
			if (!latch.await(WAIT_MINUTES, TimeUnit.MINUTES))
				throw new AdempiereException("No answer for " + WAIT_MINUTES + " minutes - cancelled, nothing imported.");
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new AdempiereException("Cancelled.");
		}
	}

	/** JFileChooser.showOpenDialog: the uploaded file under its own name (the ported code reads batch / subdivision from it), null = cancelled */
	public static File upload(String title) {
		Run r = run();
		CountDownLatch latch = new CountDownLatch(1);
		AtomicReference<File> result = new AtomicReference<>();
		AtomicReference<Exception> error = new AtomicReference<>();
		Executions.schedule(desktop(r), new EventListener<Event>() {
			@Override
			public void onEvent(Event event) throws Exception {
				try {
					// params must not be null: ZK puts its own keys into the map (NullPointerException otherwise)
					Fileupload.get(new java.util.HashMap<String, Object>(), title, "Upload", 1, -1, true, new EventListener<UploadEvent>() {
						@Override
						public void onEvent(UploadEvent e) throws Exception {
							try {
								Media m = e.getMedia();
								if (m != null)
									result.set(save(r, m));
							} catch (Exception x) {
								error.set(x);
							} finally {
								latch.countDown();
							}
						}
					});
				} catch (Exception x) {
					error.set(x);
					latch.countDown();
				}
			}
		}, new Event("onCmUpload"));
		await(latch);
		if (error.get() != null) {
			log.log(Level.WARNING, "upload", error.get());
			throw new AdempiereException("Upload failed: " + error.get().getMessage());
		}
		return result.get();
	}

	private static File save(Run r, Media m) throws IOException {
		String name = new File(m.getName().replace('\\', '/')).getName(); // no path from the client
		Path f = Files.createTempDirectory("lescomr").resolve(name);
		r.temp.add(f);
		if (m.isBinary()) {
			try (InputStream in = m.inMemory() ? new java.io.ByteArrayInputStream(m.getByteData()) : m.getStreamData()) {
				Files.copy(in, f);
			}
		} else {
			// same charset as the FileReader of the ported code
			try (Reader in = m.inMemory() ? new java.io.StringReader(m.getStringData()) : m.getReaderData();
					java.io.Writer out = Files.newBufferedWriter(f, Charset.defaultCharset())) {
				in.transferTo(out);
			}
		}
		return f.toFile();
	}

	/** JOptionPane.showConfirmDialog: 0 = yes, 1 = no */
	public static int confirm(String message) {
		Run r = run();
		desktop(r);
		CountDownLatch latch = new CountDownLatch(1);
		AtomicReference<Boolean> answer = new AtomicReference<>(Boolean.FALSE);
		r.pi.getProcessUI().ask(message, b -> {
			answer.set(b);
			latch.countDown();
		});
		await(latch);
		return Boolean.TRUE.equals(answer.get()) ? 0 : 1;
	}

	/** folder JFileChooser: temp file with the given name; {@link #download(File)} offers it to the user */
	public static File newFile(String name) {
		try {
			File f = Files.createTempDirectory("lescomr").resolve(name).toFile();
			f.deleteOnExit();
			return f;
		} catch (IOException e) {
			throw new AdempiereException("Could not create " + name + ": " + e.getMessage());
		}
	}

	/** offer the written file as a browser download when the process ends */
	public static void download(File f) {
		run().pi.getProcessUI().download(f);
	}
}
